package com.st.assistant

import android.content.Context

class NoteStore(context: Context) {
    private val prefs = context.getSharedPreferences("st_assistant_notes", Context.MODE_PRIVATE)

    fun addNote(note: String) {
        val current = getNotes().toMutableList()
        current.add(0, note)
        prefs.edit().putString("notes", current.joinToString("|||")).apply()
    }

    fun getNotes(): List<String> {
        val raw = prefs.getString("notes", "") ?: ""
        return if (raw.isBlank()) emptyList() else raw.split("|||")
    }
}
