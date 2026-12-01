package com.atlas.app.tracking

import com.atlas.app.util.GeoPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Snapshot sesi olahraga yang sedang berjalan. */
data class TrackingState(
    val active: Boolean = false,
    val type: String = "RUN",
    val startTime: Long = 0L,
    val distanceM: Double = 0.0,
    val durationSec: Long = 0L,
    val steps: Int = 0,
    val sensorSteps: Float = 0f,
    val points: List<GeoPoint> = emptyList(),
    val lightLux: Float = 0f,
    val shakeCount: Int = 0,
    val message: String? = null
) {
    val paceSecPerKm: Double
        get() = if (distanceM > 5.0) durationSec / (distanceM / 1000.0) else 0.0

    val calories: Int
        get() {
            val perKm = when (type) {
                "RUN" -> 72.0
                "CYCLE" -> 32.0
                else -> 48.0
            }
            return ((distanceM / 1000.0) * perKm).toInt()
        }
}

/**
 * State global sesi olahraga. Service menulis, UI membaca — jadi UI tetap
 * sinkron walaupun activity di-destroy dan dibuat ulang.
 */
object TrackingManager {

    private val _state = MutableStateFlow(TrackingState())
    val state: StateFlow<TrackingState> = _state.asStateFlow()

    fun update(transform: (TrackingState) -> TrackingState) {
        _state.update(transform)
    }

    fun start(type: String) {
        _state.value = TrackingState(active = true, type = type, startTime = System.currentTimeMillis())
    }

    fun reset() {
        _state.value = TrackingState()
    }

    fun notify(message: String) {
        _state.update { it.copy(message = message) }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }
}
