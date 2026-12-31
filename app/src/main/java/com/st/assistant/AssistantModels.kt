package com.st.assistant

data class ChatMessage(val isUser: Boolean, val text: String)

data class ReminderHistoryItem(
    val id: Long,
    val typeLabel: String, // "Alarm" veya "Zamanlayıcı"
    val summary: String,   // örn: "07:30" veya "300 sn"
    val hour: Int? = null,
    val minute: Int? = null,
    val seconds: Int? = null,
    val createdAt: String
)

sealed class AssistantIntent {
    data object GetTime : AssistantIntent()
    data object GetDate : AssistantIntent()
    data class SetAlarm(val hour: Int, val minute: Int) : AssistantIntent()
    data class SetTimer(val seconds: Int) : AssistantIntent()
    data class OpenApp(val query: String) : AssistantIntent()
    data class SaveNote(val content: String) : AssistantIntent()
    data object ReadNotes : AssistantIntent()
    data object OpenWifi : AssistantIntent()
    data object OpenBluetooth : AssistantIntent()
    data class Calculate(val expression: String) : AssistantIntent()
    data class Unknown(val raw: String) : AssistantIntent()
}
