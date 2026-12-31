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

data class GeminiRouterResult(
    val intent: AssistantIntent?,
    val spokenReply: String
)

class GeminiChatProvider(
    private val fallbackApiKey: String = BuildConfig.GEMINI_API_KEY,
    private val defaultModel: String = "gemini-3.5-flash-lite"
) {

    suspend fun routeOrReply(
        userMessage: String,
        recentHistory: List<ChatMessage>,
        overrideApiKey: String = "",
        overrideModel: String = defaultModel
    ): GeminiRouterResult = withContext(Dispatchers.IO) {
        val effectiveKey = overrideApiKey.trim().ifBlank { fallbackApiKey.trim() }
        val effectiveModel = normalizeModelName(overrideModel).ifBlank { defaultModel }

        if (effectiveKey.isBlank()) {
            return@withContext GeminiRouterResult(
                intent = null,
                spokenReply = "Gemini API anahtarı tanımlı değil. Sağ üstteki Ayarlar panelinden ekleyebilirsin."
            )
        }

        val endpoint =
            "https://generativelanguage.googleapis.com/v1beta/models/$effectiveModel:generateContent?key=$effectiveKey"

        val contentsArray = JSONArray().apply {
            recentHistory.takeLast(6).forEach { msg ->
                val role = if (msg.isUser) "user" else "model"
                put(
                    JSONObject().apply {
                        put("role", role)
                        put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                    }
                )
            }
            put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
                }
            )
        }

        val routerPrompt = """
            Sen ST Assistant'ın araç yönlendiricisisin. Kullanıcı mesajına göre SADECE geçerli tek bir JSON nesnesi döndür; markdown veya ekstra metin yazma.
            Şema:
            {"action":"chat|open_app|open_setting|open_url|search_web|set_alarm|set_timer|save_note|send_lan","target":"","hour":0,"minute":0,"seconds":0,"reply":""}
            Kurallar:
            - open_setting target değerleri: wifi, bluetooth, battery, sound, location, apps, display, notifications, security, accessibility, developer, root
            - set_alarm için hour (0-23), minute (0-59) doldur
            - set_timer için seconds doldur
            - chat için kısa, doğal, sesli okunabilir Türkçe yanıtı reply alanına yaz
            - Kullanıcı bir uygulama/ayar/web/alarm/not/LAN istiyorsa ilgili action'ı seç ve reply'da ne yapacağını kısaca söyle.
        """.trimIndent()

        val payload = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", routerPrompt)))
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
                return@withContext GeminiRouterResult(null, "Gemini yanıt hatası ($code)$detail")
            }

            val json = JSONObject(responseText)
            val rawText = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
                .trim()

            if (rawText.isBlank()) {
                return@withContext GeminiRouterResult(null, "Yanıt metni alınamadı.")
            }

            parseRouterJson(rawText)
        } catch (e: Exception) {
            GeminiRouterResult(null, "Bağlantı hatası: ${e.localizedMessage ?: "Gemini erişilemedi"}")
        } finally {
            connection.disconnect()
        }
    }

    private fun parseRouterJson(raw: String): GeminiRouterResult {
        val cleaned = raw
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val obj = runCatching { JSONObject(cleaned) }.getOrNull()
            ?: return GeminiRouterResult(null, cleaned)

        val action = obj.optString("action", "chat").lowercase()
        val target = obj.optString("target", "").trim()
        val reply = obj.optString("reply", "").trim().ifBlank { "Tamam." }

        val intent: AssistantIntent? = when (action) {
            "open_app" -> if (target.isNotBlank()) AssistantIntent.OpenApp(target) else null
            "open_setting" -> when (target.lowercase()) {
                "wifi" -> AssistantIntent.OpenWifi
                "bluetooth" -> AssistantIntent.OpenBluetooth
                else -> AssistantIntent.OpenSetting(target.ifBlank { "root" })
            }
            "open_url" -> if (target.isNotBlank()) AssistantIntent.OpenUrl(target) else null
            "search_web" -> if (target.isNotBlank()) AssistantIntent.SearchWeb(target) else null
            "set_alarm" -> AssistantIntent.SetAlarm(
                hour = obj.optInt("hour", 8).coerceIn(0, 23),
                minute = obj.optInt("minute", 0).coerceIn(0, 59)
            )
            "set_timer" -> {
                val sec = obj.optInt("seconds", 60).coerceAtLeast(1)
                AssistantIntent.SetTimer(sec)
            }
            "save_note" -> if (target.isNotBlank()) AssistantIntent.SaveNote(target) else null
            "send_lan" -> if (target.isNotBlank()) AssistantIntent.SendLanCommand(target) else null
            else -> null
        }

        return GeminiRouterResult(intent = intent, spokenReply = reply)
    }

    private fun normalizeModelName(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank() || trimmed.startsWith("projects/")) return ""
        return trimmed.removePrefix("models/").trim()
    }
}
