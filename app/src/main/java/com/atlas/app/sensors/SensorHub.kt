package com.atlas.app.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Membungkus SensorManager menjadi Flow yang siap dikonsumsi Compose / ViewModel.
 *
 * Sensor yang dipakai:
 *  1. TYPE_STEP_COUNTER   -> menghitung langkah (akumulatif sejak boot)
 *  2. TYPE_ACCELEROMETER  -> deteksi guncangan / intensitas gerak
 *  3. TYPE_LIGHT          -> intensitas cahaya (rekomendasi waktu lari)
 *  4. TYPE_ROTATION_VECTOR-> arah kompas (bearing pemain)
 *  Ditambah GPS melalui [LocationTracker] = 5 sumber data sensor.
 */
class SensorHub(context: Context) {

    private val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    val hasStepCounter: Boolean = manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
    val hasAccelerometer: Boolean = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
    val hasLight: Boolean = manager.getDefaultSensor(Sensor.TYPE_LIGHT) != null
    val hasCompass: Boolean = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null

    fun sensorReport(): String = buildString {
        append(if (hasStepCounter) "Pedometer ✓ " else "Pedometer ✗ ")
        append(if (hasAccelerometer) "• Akselerometer ✓ " else "• Akselerometer ✗ ")
        append(if (hasLight) "• Cahaya ✓ " else "• Cahaya ✗ ")
        append(if (hasCompass) "• Kompas ✓" else "• Kompas ✗")
    }

    // ------------------------------------------------------------------
    // Flow mentah per sensor
    // ------------------------------------------------------------------

    fun rawSteps(): Flow<Float> = sensorFlow(Sensor.TYPE_STEP_COUNTER) { it.values[0] }

    fun accelerationMagnitude(): Flow<Float> = sensorFlow(Sensor.TYPE_ACCELEROMETER) { event ->
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        sqrt(x * x + y * y + z * z)
    }

    fun lightLux(): Flow<Float> = sensorFlow(Sensor.TYPE_LIGHT) { it.values[0] }

    fun azimuth(): Flow<Float> = sensorFlow(Sensor.TYPE_ROTATION_VECTOR) { event ->
        val rotation = FloatArray(9)
        val orientation = FloatArray(3)
        SensorManager.getRotationMatrixFromVector(rotation, event.values)
        SensorManager.getOrientation(rotation, orientation)
        val degrees = Math.toDegrees(orientation[0].toDouble()).toFloat()
        if (degrees < 0) degrees + 360f else degrees
    }

    // ------------------------------------------------------------------
    // Implementasi
    // ------------------------------------------------------------------

    private fun sensorFlow(type: Int, transform: (SensorEvent) -> Float): Flow<Float> = callbackFlow {
        val sensor: Sensor? = manager.getDefaultSensor(type)
        if (sensor == null) {
            close()
            return@callbackFlow
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == type) {
                    trySend(transform(event))
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose { manager.unregisterListener(listener) }
    }

    companion object {
        /** Ambang guncangan (m/s²) di atas gravitasi normal. */
        const val SHAKE_THRESHOLD = 2.6f

        fun isShake(previousMagnitude: Float, currentMagnitude: Float): Boolean =
            abs(currentMagnitude - previousMagnitude) > SHAKE_THRESHOLD
    }
}
