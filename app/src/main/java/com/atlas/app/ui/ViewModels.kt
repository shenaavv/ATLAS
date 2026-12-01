package com.atlas.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.atlas.app.AtlasApp
import com.atlas.app.ai.AiCoach
import com.atlas.app.data.ActivityRecord
import com.atlas.app.data.CaptureZone
import com.atlas.app.data.GameRepository
import com.atlas.app.data.Mission
import com.atlas.app.data.Profile
import com.atlas.app.tracking.TrackingManager
import com.atlas.app.tracking.TrackingState
import com.atlas.app.util.Geo
import com.atlas.app.util.GeoPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel utama: menyatukan database, service pelacakan, sensor lokasi,
 * dan AI coach dalam satu state yang dipakai semua layar.
 */
class GameViewModel(app: Application) : AndroidViewModel(app) {

    private val repository: GameRepository = (app as AtlasApp).repository
    private val coach: AiCoach = (app as AtlasApp).coach
    private val locationTracker = (app as AtlasApp).locationTracker

    val profile: StateFlow<Profile?> = repository.profile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val activities: StateFlow<List<ActivityRecord>> = repository.activities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val missions: StateFlow<List<Mission>> = repository.missions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val zones: StateFlow<List<CaptureZone>> = repository.zones
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val tracking: StateFlow<TrackingState> = TrackingManager.state

    private val _currentLocation = MutableStateFlow<GeoPoint?>(null)
    val currentLocation: StateFlow<GeoPoint?> = _currentLocation

    private val _recommendation = MutableStateFlow<String?>(null)
    val recommendation: StateFlow<String?> = _recommendation

    private val _thinking = MutableStateFlow(false)
    val thinking: StateFlow<Boolean> = _thinking

    val aiReady: Boolean get() = coach.isReady

    private var locationJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            repository.ensureProfile()
            repository.ensureMissions()
        }
        observeLocation()
    }

    /** Dipanggil ulang setiap izin lokasi baru diberikan. */
    fun observeLocation() {
        locationJob?.cancel()
        locationJob = viewModelScope.launch {
            locationTracker.locationUpdates().collect { location ->
                val point = GeoPoint(location.latitude, location.longitude)
                _currentLocation.value = point
                repository.ensureZones(point)

                val captured = repository.captureZoneAt(point)
                if (captured != null) {
                    TrackingManager.notify(
                        "Zona direbut: ${captured.name} • +${captured.rewardXp} XP"
                    )
                }
            }
        }
    }

    fun startTracking(type: String) {
        val context = getApplication<Application>()
        com.atlas.app.tracking.TrackingService.start(context, type)
    }

    fun stopTracking() {
        com.atlas.app.tracking.TrackingService.stop(getApplication())
    }

    fun claimMission(mission: Mission) {
        viewModelScope.launch { repository.claimMission(mission.id) }
    }

    fun askRecommendation() {
        if (_thinking.value) return
        viewModelScope.launch {
            _thinking.value = true
            _recommendation.value = coach.dailyRecommendation()
            _thinking.value = false
        }
    }

    fun clearMessage() = TrackingManager.clearMessage()

    fun distanceToZone(zone: CaptureZone): Double {
        val here = _currentLocation.value ?: return Double.NaN
        return Geo.distanceMeters(here, GeoPoint(zone.lat, zone.lng))
    }

    fun decodeRoute(record: ActivityRecord): List<GeoPoint> = repository.decodeRoute(record.route)
}

/**
 * ViewModel khusus layar AI Coach. Percakapan hidup selama aplikasi
 * berjalan supaya konteks tidak hilang saat pindah tab.
 */
class CoachViewModel(app: Application) : AndroidViewModel(app) {

    private val coach: AiCoach = (app as AtlasApp).coach

    data class Message(val fromUser: Boolean, val text: String, val pending: Boolean = false)

    private val _messages = MutableStateFlow<List<Message>>(
        listOf(
            Message(
                fromUser = false,
                text = "Halo! Aku Coach, asisten AI ATLAS. Tanya apa saja soal latihan, " +
                    "target jarak, misi, atau zona yang perlu direbut. Aku bisa lihat statistik kamu."
            )
        )
    )
    val messages: StateFlow<List<Message>> = _messages

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy

    val aiReady: Boolean get() = coach.isReady

    fun send(text: String) {
        val question = text.trim()
        if (question.isEmpty() || _busy.value) return

        _messages.value = _messages.value + Message(true, question)
        _messages.value = _messages.value + Message(false, "Coach sedang berpikir…", pending = true)
        _busy.value = true

        viewModelScope.launch {
            val answer = coach.ask(question)
            _messages.value = _messages.value.filterNot { it.pending } + Message(false, answer)
            _busy.value = false
        }
    }

    fun suggestion(text: String) = send(text)

    fun reset() {
        coach.resetConversation()
        _messages.value = _messages.value.take(1)
    }
}
