package com.st.player.network

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.st.player.model.EpgListing
import com.st.player.model.LiveCategory
import com.st.player.model.LiveStream
import com.st.player.model.SeriesCategory
import com.st.player.model.SeriesInfoResponse
import com.st.player.model.SeriesItem
import com.st.player.model.ShortEpgResponse
import com.st.player.model.VodCategory
import com.st.player.model.VodStream
import com.st.player.model.XtreamCredentials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class XtreamApi(private val creds: XtreamCredentials) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val baseUrl = creds.serverUrl.trim().trimEnd('/')

    private suspend fun fetchJson(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw Exception("HTTP ${response.code}")
            response.body?.string() ?: ""
        }
    }

    suspend fun getLiveCategories(): List<LiveCategory> {
        val url = "$baseUrl/player_api.php?username=${creds.username}&password=${creds.password}&action=get_live_categories"
        val type = object : TypeToken<List<LiveCategory>>() {}.type
        return gson.fromJson(fetchJson(url), type) ?: emptyList()
    }

    suspend fun getLiveStreams(categoryId: String): List<LiveStream> {
        val url = "$baseUrl/player_api.php?username=${creds.username}&password=${creds.password}&action=get_live_streams&category_id=$categoryId"
        val type = object : TypeToken<List<LiveStream>>() {}.type
        return gson.fromJson(fetchJson(url), type) ?: emptyList()
    }

    suspend fun getShortEpg(streamId: Int, limit: Int = 2): List<EpgListing> {
        val url = "$baseUrl/player_api.php?username=${creds.username}&password=${creds.password}&action=get_short_epg&stream_id=$streamId&limit=$limit"
        val parsed = runCatching {
            gson.fromJson(fetchJson(url), ShortEpgResponse::class.java)
        }.getOrNull()
        return parsed?.listings.orEmpty()
    }

    suspend fun getVodCategories(): List<VodCategory> {
        val url = "$baseUrl/player_api.php?username=${creds.username}&password=${creds.password}&action=get_vod_categories"
        val type = object : TypeToken<List<VodCategory>>() {}.type
        return gson.fromJson(fetchJson(url), type) ?: emptyList()
    }

    suspend fun getVodStreams(categoryId: String): List<VodStream> {
        val url = "$baseUrl/player_api.php?username=${creds.username}&password=${creds.password}&action=get_vod_streams&category_id=$categoryId"
        val type = object : TypeToken<List<VodStream>>() {}.type
        return gson.fromJson(fetchJson(url), type) ?: emptyList()
    }

    suspend fun getSeriesCategories(): List<SeriesCategory> {
        val url = "$baseUrl/player_api.php?username=${creds.username}&password=${creds.password}&action=get_series_categories"
        val type = object : TypeToken<List<SeriesCategory>>() {}.type
        return gson.fromJson(fetchJson(url), type) ?: emptyList()
    }

    suspend fun getSeriesList(categoryId: String): List<SeriesItem> {
        val url = "$baseUrl/player_api.php?username=${creds.username}&password=${creds.password}&action=get_series&category_id=$categoryId"
        val type = object : TypeToken<List<SeriesItem>>() {}.type
        return gson.fromJson(fetchJson(url), type) ?: emptyList()
    }

    suspend fun getSeriesInfo(seriesId: Int): SeriesInfoResponse {
        val url = "$baseUrl/player_api.php?username=${creds.username}&password=${creds.password}&action=get_series_info&series_id=$seriesId"
        return gson.fromJson(fetchJson(url), SeriesInfoResponse::class.java) ?: SeriesInfoResponse()
    }

    fun buildLiveStreamUrl(streamId: Int): String =
        "$baseUrl/live/${creds.username}/${creds.password}/$streamId.m3u8"

    fun buildVodStreamUrl(streamId: Int, ext: String?): String =
        "$baseUrl/movie/${creds.username}/${creds.password}/$streamId.${ext ?: "mp4"}"

    fun buildSeriesStreamUrl(episodeId: String, ext: String?): String =
        "$baseUrl/series/${creds.username}/${creds.password}/$episodeId.${ext ?: "mp4"}"
}
