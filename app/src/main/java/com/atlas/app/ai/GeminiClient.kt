package com.atlas.app.ai

import com.atlas.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Satu giliran percakapan dengan Gemini. */
data class ChatTurn(val role: String, val text: String) // role: "user" | "model"

/**
 * Klien tipis untuk Google Gemini REST API (generateContent).
 * Dipanggil langsung lewat OkHttp supaya tidak menambah dependency SDK.
 */
class GeminiClient(
    private val apiKey: String = BuildConfig.GEMINI_API_KEY,
    private val model: String = BuildConfig.GEMINI_MODEL.ifBlank { "gemini-2.0-flash" }
) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    val isConfigured: Boolean
        get() = apiKey.isNotBlank() && !apiKey.startsWith("PASTE_")

    suspend fun chat(systemInstruction: String, history: List<ChatTurn>): String =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext "API key Gemini belum diisi. Buka secrets.properties lalu isi GEMINI_API_KEY, kemudian build ulang aplikasi."
            }

            val contents = JSONArray().apply {
                history.forEach { turn ->
                    put(
                        JSONObject()
                            .put("role", if (turn.role == "user") "user" else "model")
                            .put("parts", JSONArray().put(JSONObject().put("text", turn.text)))
                    )
                }
            }

            val payload = JSONObject()
                .put("contents", contents)
                .put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", systemInstruction))
                    )
                )
                .put(
                    "generationConfig",
                    JSONObject()
                        .put("temperature", 0.85)
                        .put("topP", 0.95)
                        .put("maxOutputTokens", 1024)
                )

            val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            runCatching {
                http.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        "Gemini menolak permintaan (${response.code}). ${raw.take(180)}"
                    } else {
                        JSONObject(raw)
                            .optJSONArray("candidates")
                            ?.optJSONObject(0)
                            ?.optJSONObject("content")
                            ?.optJSONArray("parts")
                            ?.optJSONObject(0)
                            ?.optString("text")
                            ?.takeIf { it.isNotBlank() }
                            ?: "Maaf, saya belum bisa menjawab sekarang."
                    }
                }
            }.getOrElse { error ->
                "Tidak bisa menghubungi Gemini: ${error.message ?: "kesalahan jaringan"}."
            }
        }
}
