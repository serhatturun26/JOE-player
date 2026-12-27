package com.st.player.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.st.player.model.XtreamCredentials
import com.st.player.network.M3uEntry

class PrefsStorage(private val context: Context) {
    private val prefs = context.getSharedPreferences("joe_player_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun saveCredentials(creds: XtreamCredentials) {
        prefs.edit()
            .putString("xtream_server", creds.serverUrl)
            .putString("xtream_user", creds.username)
            .putString("xtream_pass", creds.password)
            .apply()

        val current = getSavedAccounts().toMutableList()
        current.removeAll {
            it.serverUrl.trimEnd('/').equals(creds.serverUrl.trimEnd('/'), ignoreCase = true) &&
                it.username == creds.username
        }
        current.add(0, creds)
        prefs.edit().putString("saved_accounts_json", gson.toJson(current.take(10))).apply()
    }

    fun loadCredentials(): XtreamCredentials? {
        val server = prefs.getString("xtream_server", "").orEmpty().trim()
        val user = prefs.getString("xtream_user", "").orEmpty().trim()
        val pass = prefs.getString("xtream_pass", "").orEmpty().trim()
        if (server.isBlank()) return null
        return XtreamCredentials(serverUrl = server, username = user, password = pass)
    }

    fun getSavedAccounts(): List<XtreamCredentials> {
        val raw = prefs.getString("saved_accounts_json", null) ?: return emptyList()
        val type = object : TypeToken<List<XtreamCredentials>>() {}.type
        return runCatching { gson.fromJson<List<XtreamCredentials>>(raw, type) }.getOrDefault(emptyList())
    }

    fun removeSavedAccount(target: XtreamCredentials) {
        val updated = getSavedAccounts().filterNot {
            it.serverUrl.trimEnd('/').equals(target.serverUrl.trimEnd('/'), ignoreCase = true) &&
                it.username == target.username &&
                it.password == target.password
        }
        prefs.edit().putString("saved_accounts_json", gson.toJson(updated)).apply()
    }

    fun saveM3uUrl(url: String) {
        prefs.edit().putString("m3u_url", url).apply()
    }

    fun getM3uUrl(): String = prefs.getString("m3u_url", "").orEmpty()

    fun saveLastM3uUrl(url: String) {
        prefs.edit().putString("last_m3u_url", url).apply()
    }

    fun getLastM3uUrl(): String = prefs.getString("last_m3u_url", "").orEmpty()

    fun saveM3uCache(entries: List<M3uEntry>) {
        prefs.edit().putString("m3u_cache_json", gson.toJson(entries)).apply()
    }

    fun getM3uCache(): List<M3uEntry> {
        val raw = prefs.getString("m3u_cache_json", null) ?: return emptyList()
        val type = object : TypeToken<List<M3uEntry>>() {}.type
        return runCatching { gson.fromJson<List<M3uEntry>>(raw, type) }.getOrDefault(emptyList())
    }

    fun saveLastLiveStreamId(streamId: Int) {
        prefs.edit().putInt("last_live_stream_id", streamId).apply()
    }

    fun getLastLiveStreamId(): Int? {
        val value = prefs.getInt("last_live_stream_id", -1)
        return if (value >= 0) value else null
    }

    fun getFavorites(): Set<Int> {
        val raw = prefs.getStringSet("fav_live_ids", emptySet()).orEmpty()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun toggleFavorite(streamId: Int): Set<Int> {
        val next = getFavorites().toMutableSet()
        if (!next.add(streamId)) next.remove(streamId)
        prefs.edit().putStringSet("fav_live_ids", next.map { it.toString() }.toSet()).apply()
        return next
    }

    fun getM3uFavorites(): Set<String> {
        return prefs.getStringSet("fav_m3u_urls", emptySet()).orEmpty()
    }

    fun toggleM3uFavorite(url: String): Set<String> {
        val next = getM3uFavorites().toMutableSet()
        if (!next.add(url)) next.remove(url)
        prefs.edit().putStringSet("fav_m3u_urls", next).apply()
        return next
    }

    fun savePlaybackPosition(key: String, positionMs: Long) {
        if (key.isBlank()) return
        prefs.edit().putLong("pos_$key", positionMs.coerceAtLeast(0L)).apply()
    }

    fun getPlaybackPosition(key: String): Long {
        if (key.isBlank()) return 0L
        return prefs.getLong("pos_$key", 0L)
    }
}
