package com.st.player.network

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.st.player.model.EpgListing
import com.st.player.model.LiveCategory
import com.st.player.model.LiveStream
import com.st.player.model.SeriesCategory
import com.st.player.model.SeriesInfoResponse
import com.st.player.model.SeriesItem
import com.st.player.model.VodCategory
import com.st.player.model.VodStream
import com.st.player.model.XtreamCredentials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class XtreamApi(
    private val credentials: XtreamCredentials
) {
    private val gson = Gson()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val baseUrl: String
        get() = credentials.serverUrl.trim().trimEnd('/')

    private fun apiUrl(action: String, extra: String = ""): String {
        val base = "$baseUrl/player_api.php?username=${credentials.username}&password=${credentials.password}&action=$action"
        return if (extra.isBlank()) base else "$base&$extra"
    }

    private suspend fun getJson(url: String): String = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "VLC/3.0.20 LibVLC/3.0.20")
            .header("Accept", "application/json, */*")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }
    }

    suspend fun getAccountSummary(): String {
        val raw = getJson("$baseUrl/player_api.php?username=${credentials.username}&password=${credentials.password}")
        if (raw.isBlank()) return "Hesap bilgisi alınamadı"

        val root = runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
            ?: return "Hesap bilgisi alındı"
        val userInfo = root.getAsJsonObject("user_info") ?: return "Hesap bilgisi alındı"

        val status = userInfo.get("status")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
        val activeCons = userInfo.get("active_cons")?.takeIf { !it.isJsonNull }?.asString ?: "0"
        val maxCons = userInfo.get("max_connections")?.takeIf { !it.isJsonNull }?.asString ?: "1"
        val expTs = userInfo.get("exp_date")?.takeIf { !it.isJsonNull }?.asString?.toLongOrNull()
        val expText = expTs?.let {
            val sdf = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
            sdf.format(Date(it * 1000L))
        } ?: "-"
        return "Durum: $status • Bitiş: $expText • Bağlantı: $activeCons/$maxCons"
    }

    suspend fun getLiveCategories(): List<LiveCategory> {
        val raw = getJson(apiUrl("get_live_categories"))
        val type = object : TypeToken<List<LiveCategory>>() {}.type
        return runCatching { gson.fromJson<List<LiveCategory>>(raw, type) }.getOrDefault(emptyList())
    }

    suspend fun getLiveStreams(categoryId: String): List<LiveStream> {
        val raw = getJson(apiUrl("get_live_streams", "category_id=$categoryId"))
        val type = object : TypeToken<List<LiveStream>>() {}.type
        return runCatching { gson.fromJson<List<LiveStream>>(raw, type) }.getOrDefault(emptyList())
    }

    suspend fun getVodCategories(): List<VodCategory> {
        val raw = getJson(apiUrl("get_vod_categories"))
        val type = object : TypeToken<List<VodCategory>>() {}.type
        return runCatching { gson.fromJson<List<VodCategory>>(raw, type) }.getOrDefault(emptyList())
    }

    suspend fun getVodStreams(categoryId: String): List<VodStream> {
        val raw = getJson(apiUrl("get_vod_streams", "category_id=$categoryId"))
        val type = object : TypeToken<List<VodStream>>() {}.type
        return runCatching { gson.fromJson<List<VodStream>>(raw, type) }.getOrDefault(emptyList())
    }

    suspend fun getSeriesCategories(): List<SeriesCategory> {
        val raw = getJson(apiUrl("get_series_categories"))
        val type = object : TypeToken<List<SeriesCategory>>() {}.type
        return runCatching { gson.fromJson<List<SeriesCategory>>(raw, type) }.getOrDefault(emptyList())
    }

    suspend fun getSeriesList(categoryId: String): List<SeriesItem> {
        val raw = getJson(apiUrl("get_series", "category_id=$categoryId"))
        val type = object : TypeToken<List<SeriesItem>>() {}.type
        return runCatching { gson.fromJson<List<SeriesItem>>(raw, type) }.getOrDefault(emptyList())
    }

    suspend fun getSeriesInfo(seriesId: Int): SeriesInfoResponse {
        val raw = getJson(apiUrl("get_series_info", "series_id=$seriesId"))
        return gson.fromJson(raw, SeriesInfoResponse::class.java)
    }

    suspend fun getShortEpg(streamId: Int, limit: Int = 2): List<EpgListing> {
        val raw = runCatching {
            getJson(apiUrl("get_short_epg", "stream_id=$streamId&limit=$limit"))
        }.getOrDefault("")
        if (raw.isBlank()) return emptyList()

        val root = runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull() ?: return emptyList()
        val listings = root.getAsJsonArray("epg_listings") ?: return emptyList()
        val type = object : TypeToken<List<EpgListing>>() {}.type
        return runCatching { gson.fromJson<List<EpgListing>>(listings, type) }.getOrDefault(emptyList())
    }

    fun buildLiveStreamUrl(streamId: Int, extension: String = "ts"): String =
        "$baseUrl/live/${credentials.username}/${credentials.password}/$streamId.$extension"

    fun buildVodStreamUrl(streamId: Int, extension: String?): String {
        val ext = extension?.trim()?.ifBlank { "mp4" } ?: "mp4"
        return "$baseUrl/movie/${credentials.username}/${credentials.password}/$streamId.$ext"
    }

    fun buildSeriesStreamUrl(streamId: Int, extension: String?): String {
        val ext = extension?.trim()?.ifBlank { "mp4" } ?: "mp4"
        return "$baseUrl/series/${credentials.username}/${credentials.password}/$streamId.$ext"
    }
}
