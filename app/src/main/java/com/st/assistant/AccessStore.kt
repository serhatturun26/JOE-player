package com.st.assistant

import android.content.Context

class AccessStore(context: Context) {
    private val prefs = context.getSharedPreferences("st_assistant_access", Context.MODE_PRIVATE)

    fun load(): AccessPermissions = AccessPermissions(
        allowApps = prefs.getBoolean("allow_apps", true),
        allowSettings = prefs.getBoolean("allow_settings", true),
        allowWeb = prefs.getBoolean("allow_web", true),
        allowContacts = prefs.getBoolean("allow_contacts", false),
        allowLan = prefs.getBoolean("allow_lan", true)
    )

    fun save(permissions: AccessPermissions) {
        prefs.edit()
            .putBoolean("allow_apps", permissions.allowApps)
            .putBoolean("allow_settings", permissions.allowSettings)
            .putBoolean("allow_web", permissions.allowWeb)
            .putBoolean("allow_contacts", permissions.allowContacts)
            .putBoolean("allow_lan", permissions.allowLan)
            .apply()
    }

    fun getLanBaseUrl(): String {
        return prefs.getString("lan_base_url", "http://192.168.1.50:8787").orEmpty().trim()
            .ifBlank { "http://192.168.1.50:8787" }
    }

    fun saveLanBaseUrl(url: String) {
        prefs.edit().putString("lan_base_url", url.trim().ifBlank { "http://192.168.1.50:8787" }).apply()
    }
}
