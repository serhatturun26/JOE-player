package com.st.player.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

data class M3uEntry(
    val number: Int,
    val name: String,
    val group: String,
    val logo: String,
    val url: String
)

object M3uParser {
    private const val USER_AGENT = "VLC/3.0.20 LibVLC/3.0.20"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun fetchEntries(url: String): List<M3uEntry> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url.trim())
            .header("User-Agent", USER_AGENT)
            .header("Accept", "*/*")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            parse(body)
        }
    }

    fun parse(content: String): List<M3uEntry> {
        if (content.isBlank()) return emptyList()

        val entries = mutableListOf<M3uEntry>()
        var pendingName = ""
        var pendingGroup = "Genel"
        var pendingLogo = ""
        var counter = 1

        content.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { line ->
                if (line.startsWith("#EXTINF", ignoreCase = true)) {
                    pendingGroup = extractAttr(line, "group-title").ifBlank { "Genel" }
                    pendingLogo = extractAttr(line, "tvg-logo")
                    val commaIdx = line.lastIndexOf(',')
                    pendingName = if (commaIdx >= 0 && commaIdx + 1 < line.length) {
                        line.substring(commaIdx + 1).trim()
                    } else {
                        "Kanal $counter"
                    }
                } else if (!line.startsWith("#")) {
                    entries.add(
                        M3uEntry(
                            number = counter++,
                            name = pendingName.ifBlank { "Kanal ${counter - 1}" },
                            group = pendingGroup,
                            logo = pendingLogo,
                            url = line
                        )
                    )
                    pendingName = ""
                    pendingGroup = "Genel"
                    pendingLogo = ""
                }
            }

        return entries
    }

    private fun extractAttr(line: String, attr: String): String {
        val regex = Regex("""$attr\s*=\s*"([^"]*)"""", RegexOption.IGNORE_CASE)
        return regex.find(line)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }
}
