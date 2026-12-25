package com.st.player.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.st.player.model.XtreamCredentials

class PrefsStorage(context: Context) {
    private val prefs = context.getSharedPreferences("st_player_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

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

    fun saveLastLiveStreamId(streamId: Int) {
        prefs.edit().putInt("last_live_stream_id", streamId).apply()
    }

    fun getLastLiveStreamId(): Int? {
        val id = prefs.getInt("last_live_stream_id", -1)
        return if (id > 0) id else null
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
}
