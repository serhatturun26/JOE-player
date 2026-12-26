package com.st.player.network

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class XtreamUserInfo(
    @SerializedName("status") val status: String? = null,
    @SerializedName("exp_date") val expDate: String? = null,
    @SerializedName("active_cons") val activeCons: String? = null,
    @SerializedName("max_connections") val maxConnections: String? = null
)

data class XtreamAccountResponse(
    @SerializedName("user_info") val userInfo: XtreamUserInfo? = null
)

class XtreamApi(private val creds: XtreamCredentials) {
    private val gson = Gson()

    private fun baseUrl(): String = creds.serverUrl.trim().trimEnd('/')

    private fun apiUrl(action: String? = null, extra: String = ""): String {
        val base = "${baseUrl()}/player_api.php?username=${creds.username}&password=${creds.password}"
        return if (action == null) base else "$base&action=$action$extra"
    }

    private suspend fun getJson(url: String): String = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(url).build()
        sharedClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }
    }

    suspend fun getAccountSummary(): String {
        val raw = getJson(apiUrl())
        val parsed = runCatching { gson.fromJson(raw, XtreamAccountResponse::class.java) }.getOrNull()
        val info = parsed?.userInfo ?: return "Durum: Bilinmiyor"
        val expText = info.expDate?.toLongOrNull()?.let { sec ->
            val fmt = SimpleDateFormat("dd.MM.yyyy", Locale("tr"))
            fmt.format(Date(sec * 1000L))
        } ?: "Sınırsız"
        val cons = "${info.activeCons ?: "0"}/${info.maxConnections ?: "?"}"
        return "Durum: ${info.status ?: "OK"} • Bitiş: $expText • Bağlantı: $cons"
    }

    suspend fun getLiveCategories(): List<LiveCategory> {
        val json = getJson(apiUrl("get_live_categories"))
        val type = object : TypeToken<List<LiveCategory>>() {}.type
        return runCatching { gson.fromJson<List<LiveCategory>>(json, type) }.getOrNull().orEmpty()
    }

    suspend fun getLiveStreams(categoryId: String): List<LiveStream> {
        val json = getJson(apiUrl("get_live_streams", "&category_id=$categoryId"))
        val type = object : TypeToken<List<LiveStream>>() {}.type
        return runCatching { gson.fromJson<List<LiveStream>>(json, type) }.getOrNull().orEmpty()
    }

    suspend fun getShortEpg(streamId: Int, limit: Int = 2): List<EpgListing> {
        val json = getJson(apiUrl("get_short_epg", "&stream_id=$streamId&limit=$limit"))
        val parsed = runCatching { gson.fromJson(json, EpgResponse::class.java) }.getOrNull()
        return parsed?.listings.orEmpty()
    }

    suspend fun getVodCategories(): List<VodCategory> {
        val json = getJson(apiUrl("get_vod_categories"))
        val type = object : TypeToken<List<VodCategory>>() {}.type
        return runCatching { gson.fromJson<List<VodCategory>>(json, type) }.getOrNull().orEmpty()
    }

    suspend fun getVodStreams(categoryId: String): List<VodStream> {
        val json = getJson(apiUrl("get_vod_streams", "&category_id=$categoryId"))
        val type = object : TypeToken<List<VodStream>>() {}.type
        return runCatching { gson.fromJson<List<VodStream>>(json, type) }.getOrNull().orEmpty()
    }

    suspend fun getSeriesCategories(): List<SeriesCategory> {
        val json = getJson(apiUrl("get_series_categories"))
        val type = object : TypeToken<List<SeriesCategory>>() {}.type
        return runCatching { gson.fromJson<List<SeriesCategory>>(json, type) }.getOrNull().orEmpty()
    }

    suspend fun getSeriesList(categoryId: String): List<SeriesItem> {
        val json = getJson(apiUrl("get_series", "&category_id=$categoryId"))
        val type = object : TypeToken<List<SeriesItem>>() {}.type
        return runCatching { gson.fromJson<List<SeriesItem>>(json, type) }.getOrNull().orEmpty()
    }

    suspend fun getSeriesInfo(seriesId: Int): SeriesInfoResponse {
        val json = getJson(apiUrl("get_series_info", "&series_id=$seriesId"))
        return runCatching { gson.fromJson(json, SeriesInfoResponse::class.java) }
            .getOrNull()
            ?: SeriesInfoResponse()
    }

    fun buildLiveStreamUrl(streamId: Int): String =
        "${baseUrl()}/live/${creds.username}/${creds.password}/$streamId.ts"

    fun buildVodStreamUrl(streamId: Int, ext: String?): String {
        val cleanExt = ext?.trim()?.removePrefix(".")?.ifBlank { "mp4" } ?: "mp4"
        return "${baseUrl()}/movie/${creds.username}/${creds.password}/$streamId.$cleanExt"
    }

    fun buildSeriesStreamUrl(streamId: Int, ext: String?): String {
        val cleanExt = ext?.trim()?.removePrefix(".")?.ifBlank { "mp4" } ?: "mp4"
        return "${baseUrl()}/series/${creds.username}/${creds.password}/$streamId.$cleanExt"
    }

    private data class EpgResponse(
        @SerializedName("epg_listings") val listings: List<EpgListing>? = null
    )

    companion object {
        private val sharedClient: OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }
}
