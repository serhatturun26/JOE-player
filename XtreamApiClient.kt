package com.example.tvxtream

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object XtreamApiClient {
    private val gson = Gson()

    private suspend fun getJson(urlString: String): String = withContext(Dispatchers.IO) {
        val url = URL(urlString)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "TVXtreamPlayer/1.0")
        }
        try {
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun getLiveCategories(account: XtreamAccount): List<XtreamCategory> {
        val url = "${account.cleanBaseUrl}/player_api.php?username=${account.username}&password=${account.password}&action=get_live_categories"
        val json = getJson(url)
        val type = object : TypeToken<List<XtreamCategory>>() {}.type
        return runCatching { gson.fromJson<List<XtreamCategory>>(json, type) ?: emptyList() }
            .getOrDefault(emptyList())
    }

    suspend fun getLiveStreams(account: XtreamAccount, categoryId: String? = null): List<LiveStream> {
        val catParam = if (!categoryId.isNullOrBlank()) "&category_id=$categoryId" else ""
        val url = "${account.cleanBaseUrl}/player_api.php?username=${account.username}&password=${account.password}&action=get_live_streams$catParam"
        val json = getJson(url)
        val type = object : TypeToken<List<LiveStream>>() {}.type
        return runCatching { gson.fromJson<List<LiveStream>>(json, type) ?: emptyList() }
            .getOrDefault(emptyList())
    }
}
