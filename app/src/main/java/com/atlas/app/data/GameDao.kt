package com.atlas.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {

    // ---------- Profil ----------
    @Query("SELECT * FROM profile WHERE id = 1")
    fun profileFlow(): Flow<Profile?>

    @Query("SELECT * FROM profile WHERE id = 1")
    suspend fun profile(): Profile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProfile(profile: Profile)

    // ---------- Aktivitas ----------
    @Query("SELECT * FROM activities ORDER BY startTime DESC")
    fun activitiesFlow(): Flow<List<ActivityRecord>>

    @Query("SELECT * FROM activities ORDER BY startTime DESC LIMIT :limit")
    suspend fun recentActivities(limit: Int): List<ActivityRecord>

    @Query("SELECT * FROM activities WHERE id = :id")
    suspend fun activity(id: Long): ActivityRecord?

    @Insert
    suspend fun insertActivity(record: ActivityRecord): Long

    // ---------- Misi ----------
    @Query("SELECT * FROM missions ORDER BY completed ASC, id ASC")
    fun missionsFlow(): Flow<List<Mission>>

    @Query("SELECT * FROM missions")
    suspend fun missions(): List<Mission>

    @Insert
    suspend fun insertMission(mission: Mission): Long

    @Query("UPDATE missions SET progress = :progress, completed = :completed WHERE id = :id")
    suspend fun updateMissionProgress(id: Long, progress: Double, completed: Boolean)

    @Query("UPDATE missions SET claimed = 1 WHERE id = :id")
    suspend fun markClaimed(id: Long)

    @Query("DELETE FROM missions WHERE type <> 'CAPTURE'")
    suspend fun clearRotatingMissions()

    // ---------- Zona rebutan ----------
    @Query("SELECT * FROM capture_zones ORDER BY captured ASC, id ASC")
    fun zonesFlow(): Flow<List<CaptureZone>>

    @Query("SELECT * FROM capture_zones")
    suspend fun zones(): List<CaptureZone>

    @Insert
    suspend fun insertZones(zones: List<CaptureZone>)

    @Query("UPDATE capture_zones SET captured = 1, capturedAt = :time WHERE id = :id")
    suspend fun captureZone(id: Long, time: Long)

    @Query("DELETE FROM capture_zones WHERE captured = 1")
    suspend fun clearCapturedZones()

    @Query("SELECT COUNT(*) FROM capture_zones WHERE captured = 1")
    suspend fun capturedZoneCount(): Int
}
