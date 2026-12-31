package com.st.assistant

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.AlarmClock
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class ActionExecutor(private val context: Context, private val noteStore: NoteStore) {

    fun execute(intent: AssistantIntent): String {
        return when (intent) {
            AssistantIntent.GetTime -> {
                val fmt = SimpleDateFormat("HH:mm", Locale("tr", "TR"))
                "Şu an saat ${fmt.format(Date())}."
            }
            AssistantIntent.GetDate -> {
                val fmt = SimpleDateFormat("d MMMM yyyy EEEE", Locale("tr", "TR"))
                "Bugün ${fmt.format(Date())}."
            }
            is AssistantIntent.SaveNote -> {
                noteStore.addNote(intent.content)
                "Notunu kaydettim: ${intent.content}"
            }
            AssistantIntent.ReadNotes -> {
                val notes = noteStore.getNotes()
                if (notes.isEmpty()) "Kayıtlı notun bulunmuyor."
                else "Son notların: ${notes.take(3).joinToString(". ")}"
            }
            AssistantIntent.OpenWifi -> {
                context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "Wi-Fi ayarlarını açıyorum."
            }
            AssistantIntent.OpenBluetooth -> {
                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "Bluetooth ayarlarını açıyorum."
            }
            is AssistantIntent.SetAlarm -> {
                val alarmIntent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                    putExtra(AlarmClock.EXTRA_HOUR, intent.hour)
                    putExtra(AlarmClock.EXTRA_MINUTES, intent.minute)
                    putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(alarmIntent)
                "Saat ${String.format("%02d:%02d", intent.hour, intent.minute)} için alarm kuruyorum."
            }
            is AssistantIntent.SetTimer -> {
                val timerIntent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                    putExtra(AlarmClock.EXTRA_LENGTH, intent.seconds)
                    putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(timerIntent)
                "${intent.seconds} saniyelik zamanlayıcı başlatıyorum."
            }
            is AssistantIntent.OpenApp -> launchAppByName(intent.query)
            is AssistantIntent.Calculate -> calculateSimple(intent.expression)
            is AssistantIntent.Unknown -> "Bunu henüz anlayamadım. Saat, alarm, not al veya uygulama aç diyebilirsin."
        }
    }

    private fun launchAppByName(query: String): String {
        val pm = context.packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        val matched = apps.firstOrNull { app ->
            val label = pm.getApplicationLabel(app).toString().lowercase(Locale("tr", "TR"))
            label.contains(query)
        }
        return if (matched != null) {
            val launch = pm.getLaunchIntentForPackage(matched.packageName)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                "${pm.getApplicationLabel(matched)} açılıyor."
            } else {
                "Bu uygulama başlatılamıyor."
            }
        } else {
            "$query adlı uygulama bulunamadı."
        }
    }

    private fun calculateSimple(raw: String): String {
        val normalized = raw
            .replace("artı", "+")
            .replace("eksi", "-")
            .replace("çarpı", "*")
            .replace("x", "*")
            .replace("bölü", "/")
            .replace(",", ".")

        val match = Regex("""(-?\d+(?:\.\d+)?)\s*([+\-*/])\s*(-?\d+(?:\.\d+)?)""").find(normalized)
            ?: return "İşlemi tam çözemedim. Örneğin '25 artı 10' diyebilirsin."

        val a = match.groupValues[1].toDouble()
        val op = match.groupValues[2]
        val b = match.groupValues[3].toDouble()
        val result = when (op) {
            "+" -> a + b
            "-" -> a - b
            "*" -> a * b
            "/" -> if (b == 0.0) return "Sıfıra bölme yapılamaz." else a / b
            else -> return "Desteklenmeyen işlem."
        }
        val pretty = if (result % 1.0 == 0.0) result.roundToInt().toString() else String.format("%.2f", result)
        return "Sonuç $pretty."
    }
}
