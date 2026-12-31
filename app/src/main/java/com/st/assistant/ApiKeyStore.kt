package com.st.assistant

import android.content.Context

class ApiKeyStore(context: Context) {
    private val prefs = context.getSharedPreferences("st_assistant_settings", Context.MODE_PRIVATE)

    fun getApiKey(): String {
        return prefs.getString("gemini_api_key", "").orEmpty().trim()
    }

    fun saveApiKey(key: String) {
        prefs.edit().putString("gemini_api_key", key.trim()).apply()
    }

    fun clearApiKey() {
        prefs.edit().remove("gemini_api_key").apply()
    }

    fun getModel(): String {
        return prefs.getString("gemini_model", "gemini-2.5-flash").orEmpty().trim()
            .ifBlank { "gemini-2.5-flash" }
    }

    fun saveModel(model: String) {
        val clean = model.trim().ifBlank { "gemini-2.5-flash" }
        prefs.edit().putString("gemini_model", clean).apply()
    }
}
