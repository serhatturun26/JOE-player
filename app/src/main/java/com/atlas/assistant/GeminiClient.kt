package com.atlas.assistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import javax.net.ssl.HttpsURLConnection

object GeminiClient {

    fun validEndpoint(value: String): Boolean = try {
        val uri = URI(value)

        uri.scheme.equals("https", true) &&
            !uri.host.isNullOrBlank() &&
            uri.userInfo == null &&
            uri.query == null &&
            uri.fragment == null &&
            uri.rawPath == "/chat"

    } catch (_: Exception) {
        false
    }

    fun validToken(value: String) =
        value.length in 32..256 &&
            value.all { it.code in 33..126 }

    fun configured(config: Config) =
        validEndpoint(config.cloudEndpoint) &&
            validToken(config.cloudToken)

    suspend fun reply(
        config: Config,
        messages: List<Message>
    ): String = withContext(Dispatchers.IO) {

        require(config.useGemini && configured(config)) {
            "Gemini sunucu ayarlarını kontrol et."
        }

        val input = JSONArray()

        val selectedMessages =
            if (config.remember && config.shareCloudHistory) {
                messages.takeLast(16)
            } else {
                messages.takeLast(1)
            }

        selectedMessages.forEach {
            input.put(
                JSONObject()
                    .put("role", it.role)
                    .put("text", it.text.take(4000))
            )
        }

        val body = JSONObject()
            .put("messages", input)
            .toString()
            .toByteArray(Charsets.UTF_8)

        val connection = URI(config.cloudEndpoint)
            .toURL()
            .openConnection() as HttpsURLConnection

        try {
            connection.requestMethod = "POST"
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 20000
            connection.readTimeout = 90000
            connection.doOutput = true

            connection.setRequestProperty(
                "Content-Type",
                "application/json; charset=utf-8"
            )

            connection.setRequestProperty(
                "Authorization",
                "Bearer ${config.cloudToken}"
            )

            connection.setRequestProperty(
                "Accept",
                "application/json"
            )

            connection.outputStream.use {
                it.write(body)
            }

            when (val code = connection.responseCode) {

                200 -> {
                    val response = connection.inputStream
                        .bufferedReader(Charsets.UTF_8)
                        .use { reader ->

                            val chars = CharArray(100_000)
                            var n = 0

                            while (n < chars.size) {
                                val count = reader.read(
                                    chars, n, chars.size - n
                                )
                                if (count < 0) break
                                n += count
                            }

                            String(chars, 0, n)
                        }

                    JSONObject(response)
                        .optString("reply")
                        .trim()
                        .take(12000)
                        .ifBlank {
                            error("Gemini boş bir yanıt verdi.")
                        }
                }

                401, 403 ->
                    error("ATLAS_TOKEN erişim kodu geçersiz.")

                429 ->
                    error("Gemini veya sunucu kotasına ulaşıldı. Sonra tekrar dene.")

                502 ->
                    error("Gemini sağlayıcısına erişilemedi. Render'da API anahtarı ve modeli kontrol et.")

                503, 504 ->
                    error("Sunucu uyanıyor veya geçici olarak yanıt veremiyor. Tekrar dene.")

                else ->
                    error("Sunucu yanıt veremedi (HTTP $code).")
            }

        } finally {
            connection.disconnect()
        }
    }
}
