package com.st.assistant

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReminderHistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("st_assistant_reminders", Context.MODE_PRIVATE)
    private val sepRow = "||ROW||"
    private val sepCol = "::COL::"

    fun addAlarm(hour: Int, minute: Int) {
        val summary = String.format(Locale("tr", "TR"), "%02d:%02d", hour, minute)
        val item = ReminderHistoryItem(
            id = System.currentTimeMillis(),
            typeLabel = "Alarm",
            summary = summary,
            hour = hour,
            minute = minute,
            createdAt = nowLabel()
        )
        prepend(item)
    }

    fun addTimer(seconds: Int) {
        val summary = if (seconds % 60 == 0) "${seconds / 60} dk" else "$seconds sn"
        val item = ReminderHistoryItem(
            id = System.currentTimeMillis(),
            typeLabel = "Zamanlayıcı",
            summary = summary,
            seconds = seconds,
            createdAt = nowLabel()
        )
        prepend(item)
    }

    fun getAll(): List<ReminderHistoryItem> {
        val raw = prefs.getString("items", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(sepRow).mapNotNull { row ->
            val cols = row.split(sepCol)
            if (cols.size < 7) return@mapNotNull null
            ReminderHistoryItem(
                id = cols[0].toLongOrNull() ?: return@mapNotNull null,
                typeLabel = cols[1],
                summary = cols[2],
                hour = cols[3].toIntOrNull(),
                minute = cols[4].toIntOrNull(),
                seconds = cols[5].toIntOrNull(),
                createdAt = cols[6]
            )
        }
    }

    fun removeAt(index: Int) {
        val list = getAll().toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            save(list)
        }
    }

    fun clear() {
        prefs.edit().remove("items").apply()
    }

    private fun prepend(item: ReminderHistoryItem) {
        val list = getAll().toMutableList()
        list.add(0, item)
        save(list.take(30))
    }

    private fun save(items: List<ReminderHistoryItem>) {
        val encoded = items.joinToString(sepRow) { item ->
            listOf(
                item.id.toString(),
                item.typeLabel,
                item.summary,
                item.hour?.toString() ?: "",
                item.minute?.toString() ?: "",
                item.seconds?.toString() ?: "",
                item.createdAt
            ).joinToString(sepCol)
        }
        prefs.edit().putString("items", encoded).apply()
    }

    private fun nowLabel(): String {
        return SimpleDateFormat("dd.MM HH:mm", Locale("tr", "TR")).format(Date())
    }
}
