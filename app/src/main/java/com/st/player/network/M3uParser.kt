package com.st.player.network

import com.st.player.model.LiveStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object M3uParser {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun fetchLiveStreams(m3uUrl: String): List<LiveStream> = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(m3uUrl.trim()).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("M3U HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            parse(body)
        }
    }

    fun parse(content: String): List<LiveStream> {
        val result = mutableListOf<LiveStream>()
        var pendingName: String? = null
        var pendingLogo: String? = null
        var index = 1

        content.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach
            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                val logoMatch = Regex("""tvg-logo="([^"]*)"""").find(line)
                pendingLogo = logoMatch?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
                val commaIdx = line.lastIndexOf(',')
                pendingName = if (commaIdx != -1) line.substring(commaIdx + 1).trim() else "Kanal $index"
            } else if (!line.startsWith("#")) {
                val name = pendingName ?: "Kanal $index"
                result.add(
                    LiveStream(
                        num = index,
                        name = name,
                        streamId = -index,
                        streamIcon = pendingLogo,
                        categoryId = "m3u"
                    )
                )
                index++
                pendingName = null
                pendingLogo = null
            }
        }
        return result
    }
}
