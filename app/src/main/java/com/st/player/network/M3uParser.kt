package com.st.player.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class M3uEntry(
    val number: Int,
    val name: String,
    val url: String,
    val group: String = "Genel",
    val logo: String? = null
)

object M3uParser {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun fetchEntries(m3uUrl: String): List<M3uEntry> = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(m3uUrl.trim()).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("M3U HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            parse(body)
        }
    }

    fun parse(content: String): List<M3uEntry> {
        val result = mutableListOf<M3uEntry>()
        var pendingName: String? = null
        var pendingLogo: String? = null
        var pendingGroup = "Genel"
        var index = 1

        content.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach
            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                val logoMatch = Regex("""tvg-logo="([^"]*)"""").find(line)
                pendingLogo = logoMatch?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }

                val groupMatch = Regex("""group-title="([^"]*)"""").find(line)
                pendingGroup = groupMatch?.groupValues?.getOrNull(1)?.trim()?.ifBlank { "Genel" } ?: "Genel"

                val commaIdx = line.lastIndexOf(',')
                pendingName = if (commaIdx != -1) line.substring(commaIdx + 1).trim() else "Kanal $index"
            } else if (!line.startsWith("#")) {
                val name = pendingName ?: "Kanal $index"
                result.add(
                    M3uEntry(
                        number = index,
                        name = name,
                        url = line,
                        group = pendingGroup,
                        logo = pendingLogo
                    )
                )
                index++
                pendingName = null
                pendingLogo = null
                pendingGroup = "Genel"
            }
        }
        return result
    }
}
