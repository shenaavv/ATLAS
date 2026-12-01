package com.atlas.app

import android.app.Application
import com.atlas.app.ai.AiCoach
import com.atlas.app.ai.GeminiClient
import com.atlas.app.data.AppDatabase
import com.atlas.app.data.GameRepository
import com.atlas.app.sensors.LocationTracker
import com.atlas.app.sensors.SensorHub
import com.atlas.app.tracking.Notifications

class AtlasApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.get(this) }
    val repository: GameRepository by lazy { GameRepository(database.gameDao()) }
    val gemini: GeminiClient by lazy { GeminiClient() }
    val coach: AiCoach by lazy { AiCoach(repository, gemini) }
    val sensors: SensorHub by lazy { SensorHub(this) }
    val locationTracker: LocationTracker by lazy { LocationTracker(this) }

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
    }
}
