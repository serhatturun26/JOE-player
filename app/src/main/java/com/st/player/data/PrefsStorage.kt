package com.st.player.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.st.player.model.XtreamCredentials
import com.st.player.network.M3uEntry
import java.security.MessageDigest

class PrefsStorage(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("st_player_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun loadCredentials(): XtreamCredentials? {
        val server = prefs.getString("xtream_server", "").orEmpty().trim()
        val user = prefs.getString("xtream_user", "").orEmpty().trim()
        val pass = prefs.getString("xtream_pass", "").orEmpty().trim()
        if (server.isEmpty() || user.isEmpty()) return null
        return XtreamCredentials(server, user, pass)
    }

    fun saveCredentials(creds: XtreamCredentials) {
        val clean = XtreamCredentials(
            serverUrl = creds.serverUrl.trim().trimEnd('/'),
            username = creds.username.trim(),
            password = creds.password.trim()
        )
        prefs.edit()
            .putString("xtream_server", clean.serverUrl)
            .putString("xtream_user", clean.username)
            .putString("xtream_pass", clean.password)
            .apply()

        val updated = listOf(clean) + getSavedAccounts().filterNot {
            it.serverUrl.equals(clean.serverUrl, ignoreCase = true) && it.username == clean.username
        }
        prefs.edit().putString("saved_accounts_json", gson.toJson(updated.take(10))).apply()
    }

    fun getSavedAccounts(): List<XtreamCredentials> {
        val raw = prefs.getString("saved_accounts_json", null) ?: return emptyList()
        val type = object : TypeToken<List<XtreamCredentials>>() {}.type
        return runCatching { gson.fromJson<List<XtreamCredentials>>(raw, type) }
            .getOrNull()
            .orEmpty()
    }

    fun removeAccount(target: XtreamCredentials): List<XtreamCredentials> {
        val remaining = getSavedAccounts().filterNot {
            it.serverUrl.equals(target.serverUrl, ignoreCase = true) && it.username == target.username
        }
        prefs.edit().putString("saved_accounts_json", gson.toJson(remaining)).apply()
        val current = loadCredentials()
        if (current != null &&
            current.serverUrl.equals(target.serverUrl, ignoreCase = true) &&
            current.username == target.username
        ) {
            val next = remaining.firstOrNull()
            prefs.edit()
                .putString("xtream_server", next?.serverUrl.orEmpty())
                .putString("xtream_user", next?.username.orEmpty())
                .putString("xtream_pass", next?.password.orEmpty())
                .apply()
        }
        return remaining
    }

    fun getM3uUrl(): String = prefs.getString("m3u_url", "").orEmpty()

    fun saveM3uUrl(url: String) {
        prefs.edit().putString("m3u_url", url.trim()).apply()
    }

    fun getLastM3uUrl(): String = prefs.getString("last_m3u_url", "").orEmpty()

    fun saveLastM3uUrl(url: String) {
        val clean = url.trim()
        if (clean.isEmpty()) return
        prefs.edit().putString("last_m3u_url", clean).apply()
    }

    fun getM3uCache(): List<M3uEntry> {
        val raw = prefs.getString("m3u_cache_json", null) ?: return emptyList()
        val type = object : TypeToken<List<M3uEntry>>() {}.type
        return runCatching { gson.fromJson<List<M3uEntry>>(raw, type) }
            .getOrNull()
            .orEmpty()
    }

    fun saveM3uCache(entries: List<M3uEntry>) {
        runCatching {
            prefs.edit().putString("m3u_cache_json", gson.toJson(entries.take(5000))).apply()
        }
    }

    fun getFavorites(): Set<Int> {
        val raw = prefs.getStringSet("fav_live_ids", emptySet()).orEmpty()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun toggleFavorite(streamId: Int): Set<Int> {
        val current = getFavorites().toMutableSet()
        if (!current.add(streamId)) current.remove(streamId)
        prefs.edit().putStringSet("fav_live_ids", current.map { it.toString() }.toSet()).apply()
        return current
    }

    fun getM3uFavorites(): Set<String> =
        prefs.getStringSet("fav_m3u_urls", emptySet()).orEmpty().toSet()

    fun toggleM3uFavorite(url: String): Set<String> {
        val clean = url.trim()
        if (clean.isEmpty()) return getM3uFavorites()
        val current = getM3uFavorites().toMutableSet()
        if (!current.add(clean)) current.remove(clean)
        prefs.edit().putStringSet("fav_m3u_urls", current).apply()
        return current
    }

    fun getLastLiveStreamId(): Int? {
        val v = prefs.getInt("last_live_stream_id", -1)
        return if (v >= 0) v else null
    }

    fun saveLastLiveStreamId(streamId: Int) {
        prefs.edit().putInt("last_live_stream_id", streamId).apply()
    }

    fun getPlaybackPosition(key: String): Long {
        if (key.isBlank()) return 0L
        return prefs.getLong("pos_${digestKey(key)}", 0L)
    }

    fun savePlaybackPosition(key: String, positionMs: Long) {
        if (key.isBlank()) return
        val safePos = positionMs.coerceAtLeast(0L)
        prefs.edit().putLong("pos_${digestKey(key)}", safePos).apply()
    }

    private fun digestKey(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.take(8).joinToString("") { "%02x".format(it) }
    }
}
