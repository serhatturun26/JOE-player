package com.st.assistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class GeminiChatProvider(
    private val fallbackApiKey: String = BuildConfig.GEMINI_API_KEY,
    private val defaultModel: String = "gemini-2.5-flash"
) {

    suspend fun reply(
        userMessage: String,
        recentHistory: List<ChatMessage>,
        overrideApiKey: String = "",
        overrideModel: String = defaultModel
    ): String = withContext(Dispatchers.IO) {
        val effectiveKey = overrideApiKey.trim().ifBlank { fallbackApiKey.trim() }
        val effectiveModel = normalizeModelName(overrideModel).ifBlank { defaultModel }

        if (effectiveKey.isBlank()) {
            return@withContext "Gemini API anahtarı tanımlı değil. Sağ üstteki Ayarlar panelinden ekleyebilirsin."
        }

        val endpoint =
            "https://generativelanguage.googleapis.com/v1beta/models/$effectiveModel:generateContent?key=$effectiveKey"

        val contentsArray = JSONArray().apply {
            recentHistory.takeLast(8).forEach { msg ->
                val role = if (msg.isUser) "user" else "model"
                put(
                    JSONObject().apply {
                        put("role", role)
                        put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", msg.text))
                        )
                    }
                )
            }
            put(
                JSONObject().apply {
                    put("role", "user")
                    put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", userMessage))
                    )
                }
            )
        }

        val payload = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(
                        JSONObject().put(
                            "text",
                            "Sen ST Assistant adında Türkçe konuşan, kısa, doğal ve yardımsever bir sesli asistansın. Yanıtlarını sesli okunacakmış gibi akıcı ve öz yaz."
                        )
                    )
                )
            )
            put("contents", contentsArray)
        }

        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 25_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }

        try {
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() }
            }.orEmpty()

            if (code !in 200..299) {
                val apiMsg = runCatching {
                    JSONObject(responseText).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty()
                val detail = if (apiMsg.isNotBlank()) " ($apiMsg)" else ""
                return@withContext "Gemini yanıt hatası ($code)$detail"
            }

            val json = JSONObject(responseText)
            val candidates = json.optJSONArray("candidates") ?: return@withContext "Boş yanıt döndü."
            val content = candidates.optJSONObject(0)?.optJSONObject("content")
            val parts = content?.optJSONArray("parts")
            val text = parts?.optJSONObject(0)?.optString("text").orEmpty().trim()

            if (text.isBlank()) "Yanıt metni alınamadı." else text
        } catch (e: Exception) {
            "Bağlantı hatası: ${e.localizedMessage ?: "Gemini erişilemedi"}"
        } finally {
            connection.disconnect()
        }
    }

    private fun normalizeModelName(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        if (trimmed.startsWith("projects/")) return ""
        return trimmed
            .removePrefix("models/")
            .trim()
    }
}
