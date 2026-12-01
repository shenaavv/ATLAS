package com.atlas.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Profil pemain (baris tunggal, id selalu 1). */
@Entity(tableName = "profile")
data class Profile(
    @PrimaryKey val id: Int = 1,
    val name: String = "Runner",
    val level: Int = 1,
    val xp: Int = 0,
    val coins: Int = 0,
    val totalDistanceM: Double = 0.0,
    val totalSteps: Long = 0L,
    val totalActivities: Int = 0,
    val streakDays: Int = 0,
    val lastActiveDay: String = ""
)

/** Satu sesi aktivitas (lari / jalan / sepeda). */
@Entity(tableName = "activities")
data class ActivityRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,             // RUN, WALK, CYCLE
    val startTime: Long,
    val endTime: Long,
    val distanceM: Double,
    val durationSec: Long,
    val steps: Int,
    val calories: Int,
    val route: String,            // JSON [[lat,lng],...]
    val xpEarned: Int = 0,
    val coinsEarned: Int = 0
)

/** Misi harian / mingguan. */
@Entity(tableName = "missions")
data class Mission(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val type: String,             // DISTANCE, STEPS, ACTIVITIES, CAPTURE, CALORIES
    val target: Double,
    val progress: Double = 0.0,
    val rewardXp: Int = 10,
    val rewardCoins: Int = 10,
    val completed: Boolean = false,
    val claimed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/** Zona di peta yang bisa direbut (gaya Pokemon GO). */
@Entity(tableName = "capture_zones")
data class CaptureZone(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val lat: Double,
    val lng: Double,
    val radiusM: Float = 60f,
    val rewardXp: Int = 60,
    val rewardCoins: Int = 40,
    val captured: Boolean = false,
    val capturedAt: Long = 0L,
    val kind: String = "FLAG"     // FLAG, GYM, RESOURCE
)
