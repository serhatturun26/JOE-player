package com.st.assistant

data class ChatMessage(val isUser: Boolean, val text: String)

data class ReminderHistoryItem(
    val id: Long,
    val typeLabel: String,
    val summary: String,
    val hour: Int? = null,
    val minute: Int? = null,
    val seconds: Int? = null,
    val createdAt: String
)

data class AccessPermissions(
    val allowApps: Boolean = true,
    val allowSettings: Boolean = true,
    val allowWeb: Boolean = true,
    val allowContacts: Boolean = false,
    val allowLan: Boolean = true
)

sealed class AssistantIntent {
    data object GetTime : AssistantIntent()
    data object GetDate : AssistantIntent()
    data class SetAlarm(val hour: Int, val minute: Int) : AssistantIntent()
    data class SetTimer(val seconds: Int) : AssistantIntent()
    data class OpenApp(val query: String) : AssistantIntent()
    data class OpenSetting(val target: String) : AssistantIntent()
    data class OpenUrl(val url: String) : AssistantIntent()
    data class SearchWeb(val query: String) : AssistantIntent()
    data class FindContact(val name: String) : AssistantIntent()
    data class PrepareCall(val target: String) : AssistantIntent()
    data class PrepareSms(val target: String, val body: String) : AssistantIntent()
    data class SendLanCommand(val pathOrUrl: String) : AssistantIntent()
    data class SaveNote(val content: String) : AssistantIntent()
    data object ReadNotes : AssistantIntent()
    data object OpenWifi : AssistantIntent()
    data object OpenBluetooth : AssistantIntent()
    data class Calculate(val expression: String) : AssistantIntent()
    data class Unknown(val raw: String) : AssistantIntent()
}
