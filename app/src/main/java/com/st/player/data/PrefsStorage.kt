package com.st.player.data

import android.content.Context
import com.st.player.model.XtreamCredentials

class PrefsStorage(context: Context) {
    private val prefs = context.getSharedPreferences("st_player_prefs", Context.MODE_PRIVATE)

    fun saveCredentials(creds: XtreamCredentials) {
        prefs.edit()
            .putString("server_url", creds.serverUrl.trim())
            .putString("username", creds.username.trim())
            .putString("password", creds.password.trim())
            .apply()
    }

    fun loadCredentials(): XtreamCredentials? {
        val url = prefs.getString("server_url", "")?.trim().orEmpty()
        val user = prefs.getString("username", "")?.trim().orEmpty()
        val pass = prefs.getString("password", "")?.trim().orEmpty()
        if (url.isEmpty() || user.isEmpty() || pass.isEmpty()) return null
        return XtreamCredentials(url, user, pass)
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
