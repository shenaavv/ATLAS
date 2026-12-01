package com.atlas.app.data

import com.atlas.app.util.Geo
import com.atlas.app.util.GeoPoint
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.abs
import kotlin.random.Random

/**
 * Sumber kebenaran tunggal untuk seluruh data game: profil, aktivitas,
 * misi, dan zona rebutan. Semua aturan XP / level / hadiah ada di sini
 * supaya UI maupun service punya perilaku yang sama.
 */
class GameRepository(private val dao: GameDao) {

    companion object {
        const val XP_PER_LEVEL = 500
        const val DAILY_MISSION_COUNT = 5
        const val ZONE_COUNT = 6

        private val ZONE_NAMES = listOf(
            "Taman Kota", "Jembatan Tua", "Lapangan Bola", "Tugu Selatan",
            "Danau Kecil", "Alun-alun", "Bukit Hijau", "Stasiun Lama"
        )

        fun levelFor(xp: Int): Int = 1 + xp / XP_PER_LEVEL
        fun xpIntoLevel(xp: Int): Int = xp % XP_PER_LEVEL
    }

    val profile: Flow<Profile?> = dao.profileFlow()
    val activities: Flow<List<ActivityRecord>> = dao.activitiesFlow()
    val missions: Flow<List<Mission>> = dao.missionsFlow()
    val zones: Flow<List<CaptureZone>> = dao.zonesFlow()

    // ------------------------------------------------------------------
    // Inisialisasi
    // ------------------------------------------------------------------

    suspend fun ensureProfile() {
        if (dao.profile() == null) dao.saveProfile(Profile())
    }

    suspend fun ensureMissions() {
        val existing = dao.missions()
        if (existing.isNotEmpty()) return

        val defaults = listOf(
            Mission(
                title = "Lari 3 km hari ini",
                description = "Selesaikan total 3.000 m dalam satu atau beberapa sesi.",
                type = "DISTANCE",
                target = 3000.0,
                rewardXp = 80,
                rewardCoins = 50
            ),
            Mission(
                title = "5.000 langkah",
                description = "Sensor step counter mencatat langkahmu hari ini.",
                type = "STEPS",
                target = 5000.0,
                rewardXp = 60,
                rewardCoins = 35
            ),
            Mission(
                title = "Selesaikan 2 sesi",
                description = "Dua sesi olahraga apa pun (lari, jalan, atau sepeda).",
                type = "ACTIVITIES",
                target = 2.0,
                rewardXp = 70,
                rewardCoins = 40
            ),
            Mission(
                title = "Bakar 300 kkal",
                description = "Total kalori terbakar hari ini.",
                type = "CALORIES",
                target = 300.0,
                rewardXp = 90,
                rewardCoins = 55
            ),
            Mission(
                title = "Rebut 1 zona",
                description = "Datangi penanda di peta dan rebut zonanya.",
                type = "CAPTURE",
                target = 1.0,
                rewardXp = 100,
                rewardCoins = 80
            )
        )
        defaults.forEach { dao.insertMission(it) }
    }

    /** Buat zona rebutan mengelilingi posisi pemain. */
    suspend fun ensureZones(center: GeoPoint) {
        val existing = dao.zones()
        if (existing.isNotEmpty()) {
            // Kalau semua sudah direbut, buat misi baru di sekitar pemain.
            if (existing.all { it.captured }) {
                dao.clearCapturedZones()
                seedZones(center)
            }
            return
        }
        seedZones(center)
    }

    private suspend fun seedZones(center: GeoPoint) {
        val zones = ZONE_NAMES.shuffled().take(ZONE_COUNT).mapIndexed { index, name ->
            val bearing = Random.nextDouble(0.0, 360.0)
            val distance = Random.nextDouble(180.0, 550.0)
            val point = Geo.offset(center, distance, bearing)
            CaptureZone(
                name = "$name #${index + 1}",
                lat = point.lat,
                lng = point.lng,
                radiusM = 55f,
                rewardXp = 60 + Random.nextInt(0, 60),
                rewardCoins = 40 + Random.nextInt(0, 40),
                kind = listOf("FLAG", "GYM", "RESOURCE").random()
            )
        }
        dao.insertZones(zones)
    }

    // ------------------------------------------------------------------
    // Menyimpan sesi olahraga
    // ------------------------------------------------------------------

    suspend fun saveActivity(
        type: String,
        startTime: Long,
        endTime: Long,
        distanceM: Double,
        durationSec: Long,
        steps: Int,
        route: List<GeoPoint>
    ): ActivityRecord {
        ensureProfile()

        val calories = caloriesFor(type, distanceM, durationSec)

        // XP dasar + bonus jarak
        val baseXp = 20 + (distanceM / 100.0).toInt() * 2
        val baseCoins = 10 + (distanceM / 100.0).toInt()

        val record = ActivityRecord(
            type = type,
            startTime = startTime,
            endTime = endTime,
            distanceM = distanceM,
            durationSec = durationSec,
            steps = steps,
            calories = calories,
            route = encodeRoute(route),
            xpEarned = baseXp,
            coinsEarned = baseCoins
        )
        val id = dao.insertActivity(record)
        val saved = record.copy(id = id)

        val current = dao.profile() ?: Profile()
        val newXp = current.xp + baseXp
        val newStreak = computeStreak(current)
        dao.saveProfile(
            current.copy(
                xp = newXp,
                level = levelFor(newXp),
                coins = current.coins + baseCoins,
                totalDistanceM = current.totalDistanceM + distanceM,
                totalSteps = current.totalSteps + steps,
                totalActivities = current.totalActivities + 1,
                streakDays = newStreak,
                lastActiveDay = todayKey()
            )
        )

        advanceMissions(type, distanceM, steps, calories)
        return saved
    }

    private suspend fun advanceMissions(type: String, distanceM: Double, steps: Int, calories: Int) {
        dao.missions().forEach { mission ->
            if (mission.completed) return@forEach
            val delta = when (mission.type) {
                "DISTANCE" -> distanceM
                "STEPS" -> steps.toDouble()
                "ACTIVITIES" -> 1.0
                "CALORIES" -> calories.toDouble()
                else -> 0.0
            }
            if (delta <= 0.0) return@forEach
            val progress = (mission.progress + delta).coerceAtMost(mission.target)
            dao.updateMissionProgress(mission.id, progress, progress >= mission.target)
        }
    }

    private suspend fun touchCaptureMission() {
        dao.missions().forEach { mission ->
            if (mission.type != "CAPTURE" || mission.completed) return@forEach
            val progress = (mission.progress + 1.0).coerceAtMost(mission.target)
            dao.updateMissionProgress(mission.id, progress, progress >= mission.target)
        }
    }

    // ------------------------------------------------------------------
    // Zona rebutan
    // ------------------------------------------------------------------

    /** Rebut zona jika pemain berada di dalam radiusnya. Mengembalikan zona yang berhasil direbut. */
    suspend fun captureZoneAt(position: GeoPoint): CaptureZone? {
        val target = dao.zones().firstOrNull { zone ->
            !zone.captured &&
                Geo.distanceMeters(position, GeoPoint(zone.lat, zone.lng)) <= zone.radiusM
        } ?: return null

        dao.captureZone(target.id, System.currentTimeMillis())
        ensureProfile()
        val current = dao.profile() ?: Profile()
        val newXp = current.xp + target.rewardXp
        dao.saveProfile(
            current.copy(
                xp = newXp,
                level = levelFor(newXp),
                coins = current.coins + target.rewardCoins
            )
        )
        touchCaptureMission()
        return target.copy(captured = true, capturedAt = System.currentTimeMillis())
    }

    // ------------------------------------------------------------------
    // Misi
    // ------------------------------------------------------------------

    suspend fun claimMission(id: Long) {
        val mission = dao.missions().firstOrNull { it.id == id } ?: return
        if (!mission.completed || mission.claimed) return
        dao.markClaimed(id)
        ensureProfile()
        val current = dao.profile() ?: Profile()
        val newXp = current.xp + mission.rewardXp
        dao.saveProfile(
            current.copy(
                xp = newXp,
                level = levelFor(newXp),
                coins = current.coins + mission.rewardCoins
            )
        )
    }

    // ------------------------------------------------------------------
    // Helper
    // ------------------------------------------------------------------

    private fun caloriesFor(type: String, distanceM: Double, durationSec: Long): Int {
        val km = distanceM / 1000.0
        val perKm = when (type) {
            "RUN" -> 72.0
            "CYCLE" -> 32.0
            else -> 48.0
        }
        val byDistance = km * perKm
        val byTime = durationSec / 60.0 * 4.0
        return (byDistance + byTime * 0.3).toInt().coerceAtLeast(1)
    }

    private fun computeStreak(current: Profile): Int {
        val today = todayKey()
        if (current.lastActiveDay == today) return current.streakDays.coerceAtLeast(1)
        val yesterday = dayKey(-1)
        return if (current.lastActiveDay == yesterday) current.streakDays + 1 else 1
    }

    private fun todayKey(): String = dayKey(0)

    private fun dayKey(offsetDays: Int): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offsetDays) }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return "$y-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
    }

    // ------------------------------------------------------------------
    // Route <-> JSON
    // ------------------------------------------------------------------

    fun encodeRoute(points: List<GeoPoint>): String {
        val array = JSONArray()
        points.forEach { p ->
            array.put(JSONArray().put(p.lat).put(p.lng))
        }
        return array.toString()
    }

    fun decodeRoute(json: String): List<GeoPoint> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            (0 until array.length()).map { i ->
                val pair = array.getJSONArray(i)
                GeoPoint(pair.getDouble(0), pair.getDouble(1))
            }
        }.getOrDefault(emptyList())
    }

    /** Ringkasan teks profil untuk konteks AI. */
    suspend fun buildAiContext(): String {
        ensureProfile()
        val p = dao.profile() ?: Profile()
        val recent = dao.recentActivities(5)
        val missions = dao.missions()
        val zones = dao.zones()
        val captured = zones.count { it.captured }

        val sb = StringBuilder()
        sb.appendLine("DATA PENGGUNA ATLAS:")
        sb.appendLine("- Nama: ${p.name}")
        sb.appendLine("- Level ${p.level} (XP ${p.xp}, ${xpIntoLevel(p.xp)}/$XP_PER_LEVEL menuju level berikutnya)")
        sb.appendLine("- Koin: ${p.coins}")
        sb.appendLine("- Total jarak: ${"%.2f".format(p.totalDistanceM / 1000.0)} km, total ${p.totalActivities} sesi, streak ${p.streakDays} hari")
        sb.appendLine("- Total langkah: ${p.totalSteps}")
        if (recent.isEmpty()) {
            sb.appendLine("- Belum ada aktivitas tercatat.")
        } else {
            sb.appendLine("- 5 aktivitas terakhir:")
            recent.forEach { a ->
                val pace = if (a.distanceM > 0) a.durationSec / (a.distanceM / 1000.0) else 0.0
                sb.appendLine(
                    "   * ${a.type} • ${"%.2f".format(a.distanceM / 1000.0)} km • " +
                        "${a.durationSec / 60} menit • pace ${"%.0f".format(pace)} dtk/km • ${a.calories} kkal"
                )
            }
        }
        val active = missions.filter { !it.completed }
        if (active.isNotEmpty()) {
            sb.appendLine("- Misi aktif: " + active.joinToString { m ->
                "${m.title} (${m.progress.toInt()}/${m.target.toInt()})"
            })
        }
        sb.appendLine("- Zona dikuasai: $captured dari ${zones.size}")
        return sb.toString()
    }

    /** Kumpulan statistik ringkas untuk dashboard. */
    suspend fun quickStats(): Map<String, String> {
        val p = dao.profile() ?: Profile()
        return mapOf(
            "level" to p.level.toString(),
            "xp" to "${xpIntoLevel(p.xp)}/$XP_PER_LEVEL",
            "coins" to p.coins.toString(),
            "km" to "%.2f".format(p.totalDistanceM / 1000.0),
            "sessions" to p.totalActivities.toString(),
            "streak" to p.streakDays.toString()
        )
    }

    fun distanceBetween(a: GeoPoint, b: GeoPoint): Double = abs(Geo.distanceMeters(a, b))
}
