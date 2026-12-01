package com.atlas.app.tracking

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.atlas.app.AtlasApp
import com.atlas.app.sensors.LocationTracker
import com.atlas.app.sensors.SensorHub
import com.atlas.app.util.Fmt
import com.atlas.app.util.Geo
import com.atlas.app.util.GeoPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service yang merekam sesi olahraga walaupun aplikasi
 * di-background-kan (pola yang sama dengan Strava).
 *
 * Memakai 4 sensor sekaligus:
 *  - GPS (FusedLocationProvider) untuk jarak & rute
 *  - Step counter untuk jumlah langkah
 *  - Accelerometer untuk deteksi guncangan
 *  - Light sensor untuk intensitas cahaya sekitar
 */
class TrackingService : Service() {

    companion object {
        const val ACTION_START = "com.atlas.app.action.START"
        const val ACTION_STOP = "com.atlas.app.action.STOP"
        const val EXTRA_TYPE = "extra_type"

        fun start(context: Context, type: String) {
            val intent = Intent(context, TrackingService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_TYPE, type)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, TrackingService::class.java).setAction(ACTION_STOP)
            ContextCompat.startForegroundService(context, intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val saveScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var sensors: SensorHub
    private lateinit var locationTracker: LocationTracker
    private var sessionJobs = mutableListOf<Job>()

    private var sessionType = "RUN"
    private var stepBaseline: Float? = null
    private var lastPoint: GeoPoint? = null
    private var lastMagnitude: Float = 0f
    private var lastShakeAt: Long = 0L
    private var lastNotificationAt: Long = 0L

    override fun onCreate() {
        super.onCreate()
        sensors = SensorHub(this)
        locationTracker = LocationTracker(this)
        Notifications.createChannels(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Wajib memanggil startForeground secepat mungkin setelah startForegroundService(),
        // termasuk untuk ACTION_STOP, supaya tidak terkena ANR / crash di Android 8+.
        Notifications.startForegroundSafely(
            this,
            Notifications.tracking(this, TrackingManager.state.value)
        )
        when (intent?.action) {
            ACTION_START -> {
                sessionType = intent.getStringExtra(EXTRA_TYPE) ?: "RUN"
                if (!TrackingManager.state.value.active) beginSession()
            }
            ACTION_STOP -> finishSession()
        }
        return START_NOT_STICKY
    }

    // ------------------------------------------------------------------
    // Sesi
    // ------------------------------------------------------------------

    private fun beginSession() {
        TrackingManager.start(sessionType)
        stepBaseline = null
        lastPoint = null
        lastMagnitude = 0f
        lastShakeAt = 0L

        Notifications.startForegroundSafely(
            this,
            Notifications.tracking(this, TrackingManager.state.value)
        )

        sessionJobs.forEach { it.cancel() }
        sessionJobs = mutableListOf(
            startLocationJob(),
            startStepJob(),
            startAccelerometerJob(),
            startLightJob(),
            startTimerJob()
        )
    }

    private fun startLocationJob(): Job = serviceScope.launch {
        locationTracker.locationUpdates().collect { location ->
            val point = GeoPoint(location.latitude, location.longitude)
            val previous = lastPoint
            var added = 0.0
            if (previous == null) {
                added = 0.0
            } else {
                val d = Geo.distanceMeters(previous, point)
                if (d >= 2.0) added = d
            }
            if (previous == null || added > 0.0) lastPoint = point

            val state = TrackingManager.state.value
            val newDistance = state.distanceM + added
            val points = if (added > 0.0 || state.points.isEmpty()) state.points + point else state.points

            TrackingManager.update {
                it.copy(distanceM = newDistance, points = points)
            }
            maybeUpdateNotification()
        }
    }

    private fun startStepJob(): Job = serviceScope.launch {
        sensors.rawSteps().collect { raw ->
            val baseline = stepBaseline
            if (baseline == null) {
                stepBaseline = raw
                TrackingManager.update { it.copy(sensorSteps = raw) }
            } else {
                val steps = (raw - baseline).toInt().coerceAtLeast(0)
                TrackingManager.update { it.copy(steps = steps, sensorSteps = raw) }
            }
        }
    }

    private fun startAccelerometerJob(): Job = serviceScope.launch {
        sensors.accelerationMagnitude().collect { magnitude ->
            val previous = lastMagnitude
            lastMagnitude = magnitude
            if (previous > 0f && SensorHub.isShake(previous, magnitude)) {
                val now = System.currentTimeMillis()
                if (now - lastShakeAt > 350L) {
                    lastShakeAt = now
                    TrackingManager.update { it.copy(shakeCount = it.shakeCount + 1) }
                }
            }
        }
    }

    private fun startLightJob(): Job = serviceScope.launch {
        sensors.lightLux().collect { lux ->
            TrackingManager.update { it.copy(lightLux = lux) }
        }
    }

    private fun startTimerJob(): Job = serviceScope.launch {
        while (isActive) {
            delay(1000L)
            val state = TrackingManager.state.value
            if (!state.active) break
            val elapsed = (System.currentTimeMillis() - state.startTime) / 1000L
            TrackingManager.update { it.copy(durationSec = elapsed) }
        }
    }

    private fun maybeUpdateNotification() {
        val now = System.currentTimeMillis()
        if (now - lastNotificationAt < 3000L) return
        lastNotificationAt = now
        runCatching {
            Notifications.startForegroundSafely(
                this,
                Notifications.tracking(this, TrackingManager.state.value)
            )
        }
    }

    // ------------------------------------------------------------------
    // Akhir sesi
    // ------------------------------------------------------------------

    private fun finishSession() {
        sessionJobs.forEach { it.cancel() }
        sessionJobs = mutableListOf()

        val state = TrackingManager.state.value
        if (!state.active) {
            stopForegroundAndSelf()
            return
        }

        TrackingManager.update { it.copy(active = false) }
        val app = application as AtlasApp
        val endTime = System.currentTimeMillis()

        saveScope.launch {
            runCatching {
                val saved = app.repository.saveActivity(
                    type = state.type,
                    startTime = state.startTime,
                    endTime = endTime,
                    distanceM = state.distanceM,
                    durationSec = state.durationSec,
                    steps = state.steps,
                    route = state.points
                )
                Notifications.activityFinished(
                    this@TrackingService,
                    "Sesi ${saved.type} tersimpan",
                    "${Fmt.distance(saved.distanceM)} • +${saved.xpEarned} XP • +${saved.coinsEarned} koin"
                )
                TrackingManager.notify(
                    "Sesi selesai! ${Fmt.distance(state.distanceM)} • +${saved.xpEarned} XP"
                )
            }
            stopForegroundAndSelf()
        }
    }

    private fun stopForegroundAndSelf() {
        Notifications.stopForeground(this)
        stopSelf()
    }

    override fun onDestroy() {
        sessionJobs.forEach { it.cancel() }
        serviceScope.coroutineContext[Job]?.cancel()
        super.onDestroy()
    }
}
