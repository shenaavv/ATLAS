package com.atlas.app.ai

import com.atlas.app.data.GameRepository

/**
 * Lapisan "produk" di atas Gemini: menyiapkan konteks pemain, riwayat obrolan,
 * dan fallback rekomendasi berbasis aturan kalau API key belum diisi / offline.
 */
class AiCoach(
    private val repository: GameRepository,
    private val client: GeminiClient
) {

    private val history = mutableListOf<ChatTurn>()

    val isReady: Boolean get() = client.isConfigured

    fun resetConversation() {
        history.clear()
    }

    /** Tanya-jawab bebas, konteks pemain selalu disertakan. */
    suspend fun ask(question: String): String {
        val prompt = question.trim()
        if (prompt.isEmpty()) return ""
        if (!client.isConfigured) return offlineAnswer(prompt)

        history.add(ChatTurn("user", prompt))
        val answer = client.chat(systemInstruction(), history.toList())
        history.add(ChatTurn("model", answer))
        trimHistory()
        return answer
    }

    /** Rekomendasi harian yang dipakai di dashboard. */
    suspend fun dailyRecommendation(): String {
        val prompt = "Berikan rencana latihan singkat untuk hari ini berdasarkan data saya: " +
            "target jarak, jenis latihan, saran zona yang perlu saya rebut, dan 1 tips kesehatan. " +
            "Maksimal 4 poin, tiap poin satu baris pendek."
        if (!client.isConfigured) return offlineDailyRecommendation()
        return ask(prompt)
    }

    private fun trimHistory() {
        while (history.size > 20) history.removeAt(0)
    }

    private suspend fun systemInstruction(): String = buildString {
        append("Kamu adalah \"Coach\", pelatih kebugaran virtual di aplikasi ATLAS. ")
        append("ATLAS menggabungkan pelacakan aktivitas (lari/jalan/sepeda) dengan misi dan zona rebutan berbasis lokasi. ")
        append("Jawab dalam Bahasa Indonesia yang santai tapi jelas, singkat (maksimal 120 kata), ")
        append("dan selalu kaitkan saranmu dengan data pemain. ")
        append("Kalau pemain bertanya di luar topik olahraga/lokasi/game, jawab ramah lalu arahkan lagi ke aktivitas.\n\n")
        append(repository.buildAiContext())
    }

    // ------------------------------------------------------------------
    // Fallback tanpa API key (tetap bermanfaat)
    // ------------------------------------------------------------------

    private suspend fun offlineAnswer(question: String): String {
        val stats = repository.quickStats()
        return "Mode offline aktif (GEMINI_API_KEY belum diisi).\n\n" +
            "Ringkasan kamu: Level ${stats["level"]} • ${stats["km"]} km total • ${stats["sessions"]} sesi • streak ${stats["streak"]} hari.\n\n" +
            "Saran umum untuk \"${question.take(60)}\":\n" +
            "• Mulai dengan pemanasan 5 menit jalan cepat.\n" +
            "• Target realistis: tambah 10% jarak dari sesi sebelumnya.\n" +
            "• Rebut minimal satu zona per sesi supaya XP naik lebih cepat."
    }

    private suspend fun offlineDailyRecommendation(): String {
        val stats = repository.quickStats()
        return "Target hari ini:\n" +
            "• Jarak: 3 km (kamu sudah ${stats["km"]} km total)\n" +
            "• 1 zona terdekat di peta untuk XP tambahan\n" +
            "• Jaga pace mudah, cocok untuk memperpanjang streak ${stats["streak"]} hari\n" +
            "• Minum 500 ml air setiap 20 menit latihan"
    }
}
