package com.st.assistant

import android.content.Context

class NoteStore(context: Context) {
    private val prefs = context.getSharedPreferences("st_assistant_notes", Context.MODE_PRIVATE)

    fun addNote(note: String) {
        val current = getNotes().toMutableList()
        current.add(0, note)
        saveNotes(current)
    }

    fun removeNoteAt(index: Int) {
        val current = getNotes().toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
            saveNotes(current)
        }
    }

    fun clearNotes() {
        prefs.edit().remove("notes").apply()
    }

    fun getNotes(): List<String> {
        val raw = prefs.getString("notes", "") ?: ""
        return if (raw.isBlank()) emptyList() else raw.split("|||")
    }

    private fun saveNotes(notes: List<String>) {
        prefs.edit().putString("notes", notes.joinToString("|||")).apply()
    }
}
