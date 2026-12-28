package com.atlas.assistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import javax.net.ssl.HttpsURLConnection

object AtlasClient {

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

    suspend fun reply(
        config: Config,
        messages: List<Message>
    ): String = withContext(Dispatchers.IO) {

        require(validEndpoint(config.endpoint)) {
            "Ayarlar bölümünde HTTPS sunucu adresini /chat ile bitir."
        }

        require(config.token.isNotBlank()) {
            "Sunucu erişim kodunu ayarlara gir."
        }

        val input = JSONArray()

        (
            if (config.remember)
                messages.takeLast(16)
            else
                messages.takeLast(1)
        ).forEach {

            input.put(
                JSONObject()
                    .put("role", it.role)
                    .put("text", it.text.take(4000))
            )
        }

        val body = JSONObject()
            .put("messages", input)
            .toString()

        val connection = URI(config.endpoint)
            .toURL()
            .openConnection() as HttpsURLConnection

        try {

            connection.requestMethod = "POST"

            connection.instanceFollowRedirects = false

            connection.connectTimeout = 12000

            connection.readTimeout = 65000

            connection.doOutput = true

            connection.setRequestProperty(
                "Content-Type",
                "application/json; charset=utf-8"
            )

            connection.setRequestProperty(
                "Authorization",
                "Bearer ${config.token}"
            )

            connection.setRequestProperty(
                "Accept",
                "application/json"
            )

            connection.outputStream.use {
                it.write(
                    body.toByteArray(Charsets.UTF_8)
                )
            }

            when (val code = connection.responseCode) {

                200 -> {

                    val response = connection.inputStream
                        .bufferedReader(Charsets.UTF_8)
                        .use { it.readText() }

                    JSONObject(response)
                        .optString("reply")
                        .trim()
                        .take(12000)
                        .ifBlank {
                            error(
                                "Atlas sunucudan boş bir yanıt aldı."
                            )
                        }
                }

                401, 403 -> error(
                    "Sunucu erişim kodu geçersiz."
                )

                429 -> error(
                    "İstek sınırına ulaşıldı. Biraz sonra tekrar dene."
                )

                502, 503, 504 -> error(
                    "Yapay zekâ sağlayıcısı şu anda yanıt veremiyor."
                )

                else -> error(
                    "Sunucu yanıt veremedi (HTTP $code)."
                )
            }

        } finally {

            connection.disconnect()
        }
    }
}
