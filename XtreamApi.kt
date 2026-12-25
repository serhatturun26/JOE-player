package com.st.player.network

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.st.player.model.LiveCategory
import com.st.player.model.LiveStream
import com.st.player.model.XtreamCredentials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class XtreamApi(private val creds: XtreamCredentials) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val baseUrl = creds.serverUrl.trimEnd('/')

    private suspend fun fetchJson(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw Exception("HTTP ${response.code}")
            response.body?.string() ?: ""
        }
    }

    suspend fun getLiveCategories(): List<LiveCategory> {
        val url = "$baseUrl/player_api.php?username=${creds.username}&password=${creds.password}&action=get_live_categories"
        val json = fetchJson(url)
        val type = object : TypeToken<List<LiveCategory>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }

    suspend fun getLiveStreams(categoryId: String): List<LiveStream> {
        val url = "$baseUrl/player_api.php?username=${creds.username}&password=${creds.password}&action=get_live_streams&category_id=$categoryId"
        val json = fetchJson(url)
        val type = object : TypeToken<List<LiveStream>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }

    fun buildLiveStreamUrl(streamId: Int): String {
        return "$baseUrl/live/${creds.username}/${creds.password}/$streamId.m3u8"
    }
}
