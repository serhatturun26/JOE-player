package com.st.player.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.st.player.model.XtreamCredentials
import com.st.player.network.M3uEntry
import java.security.MessageDigest

class PrefsStorage(context: Context) {
    private val prefs = context.getSharedPreferences("st_player_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    private fun stableKey(prefix: String, raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }.take(16)
        return "${prefix}_$hex"
    }

    fun saveCredentials(creds: XtreamCredentials) {
        val clean = XtreamCredentials(
            serverUrl = creds.serverUrl.trim().trimEnd('/'),
            username = creds.username.trim(),
            password = creds.password.trim()
        )
        val accounts = getSavedAccounts().toMutableList()
        accounts.removeAll {
            it.serverUrl.equals(clean.serverUrl, ignoreCase = true) &&
                it.username.equals(clean.username, ignoreCase = true)
        }
        accounts.add(0, clean)

        prefs.edit()
            .putString("server_url", clean.serverUrl)
            .putString("username", clean.username)
            .putString("password", clean.password)
            .putString("saved_accounts_json", gson.toJson(accounts.take(10)))
            .apply()
    }

    fun removeAccount(target: XtreamCredentials): List<XtreamCredentials> {
        val remaining = getSavedAccounts().filterNot {
            it.serverUrl.equals(target.serverUrl, ignoreCase = true) &&
                it.username.equals(target.username, ignoreCase = true)
        }
        prefs.edit()
            .putString("saved_accounts_json", gson.toJson(remaining))
            .apply()

        val active = loadCredentials()
        if (active != null &&
            active.serverUrl.equals(target.serverUrl, ignoreCase = true) &&
            active.username.equals(target.username, ignoreCase = true)
        ) {
            val next = remaining.firstOrNull()
            prefs.edit()
                .putString("server_url", next?.serverUrl.orEmpty())
                .putString("username", next?.username.orEmpty())
                .putString("password", next?.password.orEmpty())
                .apply()
        }
        return remaining
    }

    fun loadCredentials(): XtreamCredentials? {
        val url = prefs.getString("server_url", "")?.trim().orEmpty()
        val user = prefs.getString("username", "")?.trim().orEmpty()
        val pass = prefs.getString("password", "")?.trim().orEmpty()
        if (url.isEmpty() || user.isEmpty() || pass.isEmpty()) return null
        return XtreamCredentials(url, user, pass)
    }

    fun getSavedAccounts(): List<XtreamCredentials> {
        val json = prefs.getString("saved_accounts_json", null)
        if (!json.isNullOrBlank()) {
            val type = object : TypeToken<List<XtreamCredentials>>() {}.type
            val parsed = runCatching { gson.fromJson<List<XtreamCredentials>>(json, type) }.getOrNull()
            if (!parsed.isNullOrEmpty()) return parsed
        }
        val current = loadCredentials()
        return if (current != null) listOf(current) else emptyList()
    }

    fun saveM3uUrl(url: String) {
        prefs.edit().putString("m3u_url", url.trim()).apply()
    }

    fun getM3uUrl(): String = prefs.getString("m3u_url", "").orEmpty()

    fun saveM3uCache(entries: List<M3uEntry>) {
        prefs.edit().putString("m3u_cache_json", gson.toJson(entries.take(5000))).apply()
    }

    fun getM3uCache(): List<M3uEntry> {
        val json = prefs.getString("m3u_cache_json", null) ?: return emptyList()
        val type = object : TypeToken<List<M3uEntry>>() {}.type
        return runCatching { gson.fromJson<List<M3uEntry>>(json, type) }.getOrNull().orEmpty()
    }

    fun saveLastLiveStreamId(streamId: Int) {
        prefs.edit().putInt("last_live_stream_id", streamId).apply()
    }

    fun getLastLiveStreamId(): Int? {
        val id = prefs.getInt("last_live_stream_id", -1)
        return if (id > 0) id else null
    }

    fun savePlaybackPosition(mediaKey: String, positionMs: Long) {
        if (mediaKey.isBlank()) return
        val safePos = if (positionMs < 15_000L) 0L else positionMs
        prefs.edit().putLong(stableKey("pos", mediaKey), safePos).apply()
    }

    fun getPlaybackPosition(mediaKey: String): Long {
        if (mediaKey.isBlank()) return 0L
        return prefs.getLong(stableKey("pos", mediaKey), 0L)
    }

    fun getFavorites(): Set<Int> =
        prefs.getStringSet("fav_streams", emptySet())
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet()
            ?: emptySet()

    fun toggleFavorite(streamId: Int): Set<Int> {
        val current = getFavorites().toMutableSet()
        if (!current.add(streamId)) {
            current.remove(streamId)
        }
        prefs.edit()
            .putStringSet("fav_streams", current.map { it.toString() }.toSet())
            .apply()
        return current
    }

    fun getM3uFavorites(): Set<String> =
        prefs.getStringSet("fav_m3u_urls", emptySet())?.toSet() ?: emptySet()

    fun toggleM3uFavorite(url: String): Set<String> {
        val clean = url.trim()
        if (clean.isEmpty()) return getM3uFavorites()
        val current = getM3uFavorites().toMutableSet()
        if (!current.add(clean)) {
            current.remove(clean)
        }
        prefs.edit().putStringSet("fav_m3u_urls", current).apply()
        return current
    }
}
