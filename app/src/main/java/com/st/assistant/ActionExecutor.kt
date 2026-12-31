package com.st.assistant

import android.Manifest
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class ActionExecutor(
    private val context: Context,
    private val noteStore: NoteStore,
    private val permissionsProvider: () -> AccessPermissions = { AccessPermissions() },
    private val lanBaseUrlProvider: () -> String = { "http://192.168.1.50:8787" }
) {

    fun execute(intent: AssistantIntent): String {
        val perms = permissionsProvider()
        return when (intent) {
            AssistantIntent.GetTime -> "Şu an saat ${SimpleDateFormat("HH:mm", Locale("tr", "TR")).format(Date())}."
            AssistantIntent.GetDate -> "Bugün ${SimpleDateFormat("d MMMM yyyy EEEE", Locale("tr", "TR")).format(Date())}."
            is AssistantIntent.SaveNote -> {
                noteStore.addNote(intent.content)
                "Notunu kaydettim: ${intent.content}"
            }
            AssistantIntent.ReadNotes -> {
                val notes = noteStore.getNotes()
                if (notes.isEmpty()) "Kayıtlı notun bulunmuyor."
                else "Son notların: ${notes.take(3).joinToString(". ")}"
            }
            AssistantIntent.OpenWifi -> openSettingIfAllowed(perms, Settings.ACTION_WIFI_SETTINGS, "Wi-Fi ayarlarını açıyorum.")
            AssistantIntent.OpenBluetooth -> openSettingIfAllowed(perms, Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth ayarlarını açıyorum.")
            is AssistantIntent.OpenSetting -> {
                val action = when (intent.target) {
                    "battery" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
                    "sound" -> Settings.ACTION_SOUND_SETTINGS
                    "location" -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
                    "apps" -> Settings.ACTION_APPLICATION_SETTINGS
                    "display" -> Settings.ACTION_DISPLAY_SETTINGS
                    "notifications" -> Settings.ACTION_APP_NOTIFICATION_SETTINGS
                    "security" -> Settings.ACTION_SECURITY_SETTINGS
                    "accessibility" -> Settings.ACTION_ACCESSIBILITY_SETTINGS
                    "developer" -> Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
                    else -> Settings.ACTION_SETTINGS
                }
                openSettingIfAllowed(perms, action, "İlgili ayar ekranını açıyorum.")
            }
            is AssistantIntent.OpenUrl -> {
                if (!perms.allowWeb) return "Web erişimi Ayarlar'da kapalı."
                val fixed = if (intent.url.startsWith("http")) intent.url else "https://${intent.url}"
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fixed)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "${intent.url} açılıyor."
            }
            is AssistantIntent.SearchWeb -> {
                if (!perms.allowWeb) return "Web erişimi Ayarlar'da kapalı."
                val search = Intent(Intent.ACTION_WEB_SEARCH).apply {
                    putExtra(SearchManager.QUERY, intent.query)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(search)
                "\"${intent.query}\" için arama açılıyor."
            }
            is AssistantIntent.FindContact -> findContact(intent.name, perms.allowContacts)
            is AssistantIntent.PrepareCall -> {
                val digits = intent.target.filter { it.isDigit() || it == '+' }
                if (digits.isBlank()) return "Numara bulunamadı."
                val callIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(callIntent)
                "$digits için arama ekranını açıyorum."
            }
            is AssistantIntent.PrepareSms -> {
                val digits = intent.target.filter { it.isDigit() || it == '+' }
                val uri = if (digits.isNotBlank()) Uri.parse("smsto:$digits") else Uri.parse("smsto:")
                val smsIntent = Intent(Intent.ACTION_SENDTO, uri).apply {
                    putExtra("sms_body", intent.body)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(smsIntent)
                "Mesaj ekranını açıyorum."
            }
            is AssistantIntent.SendLanCommand -> "Yerel ağ isteği hazırlanıyor..."
            is AssistantIntent.SetAlarm -> {
                val alarmIntent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                    putExtra(AlarmClock.EXTRA_HOUR, intent.hour)
                    putExtra(AlarmClock.EXTRA_MINUTES, intent.minute)
                    putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(alarmIntent)
                "Saat ${String.format(Locale("tr", "TR"), "%02d:%02d", intent.hour, intent.minute)} için alarm kuruyorum."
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
            is AssistantIntent.OpenApp -> {
                if (!perms.allowApps) return "Uygulama açma izni Ayarlar'da kapalı."
                launchAppByName(intent.query)
            }
            is AssistantIntent.Calculate -> calculateSimple(intent.expression)
            is AssistantIntent.Unknown -> "Bunu henüz anlayamadım."
        }
    }

    suspend fun executeLanCommand(pathOrUrl: String): String = withContext(Dispatchers.IO) {
        val perms = permissionsProvider()
        if (!perms.allowLan) return@withContext "Yerel ağ erişimi Ayarlar panelinde kapalı."

        val base = lanBaseUrlProvider().trimEnd('/')
        val fullUrl = if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) {
            pathOrUrl
        } else {
            val cleanPath = pathOrUrl.trimStart('/')
            "$base/$cleanPath"
        }

        val conn = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5_000
            readTimeout = 8_000
        }
        return@withContext try {
            val code = conn.responseCode
            if (code in 200..299) "Yerel ağ isteği başarılı ($code): $fullUrl"
            else "Yerel ağ yanıtı ($code): $fullUrl"
        } catch (e: Exception) {
            "Yerel ağ hatası: ${e.localizedMessage ?: "cihaza ulaşılamadı"}"
        } finally {
            conn.disconnect()
        }
    }

    private fun openSettingIfAllowed(perms: AccessPermissions, action: String, msg: String): String {
        if (!perms.allowSettings) return "Ayarlar erişimi Ayarlar panelinde kapalı."
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return msg
    }

    private fun findContact(name: String, allowed: Boolean): String {
        if (!allowed) return "Kişiler erişimi Ayarlar panelinde kapalı."
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return "Rehberi okumak için Kişiler izni vermelisin."

        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
            arrayOf("%$name%"),
            null
        ) ?: return "Rehber sorgulanamadı."

        cursor.use {
            if (it.moveToFirst()) {
                val displayName = it.getString(0) ?: name
                val number = it.getString(1) ?: ""
                return "$displayName: $number"
            }
        }
        return "\"$name\" adlı kişi rehberde bulunamadı."
    }

    private fun launchAppByName(query: String): String {
        val pm = context.packageManager
        val q = query.lowercase(Locale("tr", "TR")).trim()

        // 1) Doğrudan paket adı eşleşmesi
        pm.getLaunchIntentForPackage(q)?.let { launch ->
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
            return "$q açılıyor."
        }

        // 2) Launcher'daki tüm görünen uygulamalar
        val mainIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        val matchedActivity = resolveInfos.firstOrNull { info ->
            val label = info.loadLabel(pm).toString().lowercase(Locale("tr", "TR"))
            val pkg = info.activityInfo.packageName.lowercase(Locale("tr", "TR"))
            label.contains(q) || pkg.contains(q)
        }
        if (matchedActivity != null) {
            val pkg = matchedActivity.activityInfo.packageName
            val launch = pm.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                return "${matchedActivity.loadLabel(pm)} açılıyor."
            }
        }

        // 3) Yedek: yüklü uygulama listesi
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        val matchedApp = apps.firstOrNull { app ->
            pm.getApplicationLabel(app).toString().lowercase(Locale("tr", "TR")).contains(q)
        } ?: return "$query adlı uygulama bulunamadı."

        val launch = pm.getLaunchIntentForPackage(matchedApp.packageName) ?: return "Bu uygulama başlatılamıyor."
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
        return "${pm.getApplicationLabel(matchedApp)} açılıyor."
    }

    private fun calculateSimple(raw: String): String {
        val normalized = raw
            .replace("artı", "+").replace("eksi", "-")
            .replace("çarpı", "*").replace("x", "*")
            .replace("bölü", "/").replace(",", ".")

        val match = Regex("""(-?\d+(?:\.\d+)?)\s*([+\-*/])\s*(-?\d+(?:\.\d+)?)""").find(normalized)
            ?: return "İşlemi tam çözemedim."
        val a = match.groupValues[1].toDouble()
        val b = match.groupValues[3].toDouble()
        val result = when (match.groupValues[2]) {
            "+" -> a + b
            "-" -> a - b
            "*" -> a * b
            "/" -> if (b == 0.0) return "Sıfıra bölme yapılamaz." else a / b
            else -> return "Desteklenmeyen işlem."
        }
        val pretty = if (result % 1.0 == 0.0) result.roundToInt().toString() else String.format(Locale("tr", "TR"), "%.2f", result)
        return "Sonuç $pretty."
    }
}
