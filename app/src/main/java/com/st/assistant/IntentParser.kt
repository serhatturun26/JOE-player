package com.st.assistant

import java.util.Locale

object IntentParser {
    fun parse(input: String): AssistantIntent {
        val text = input.lowercase(Locale("tr", "TR")).trim()

        if (text.contains("saat kaç") || text == "saat") return AssistantIntent.GetTime
        if (text.contains("bugün ayın kaçı") || text.contains("tarih") || text.contains("günlerden ne")) {
            return AssistantIntent.GetDate
        }

        if (text.startsWith("not al") || text.contains("not kaydet")) {
            val content = text.removePrefix("not al").removePrefix("not kaydet").trim(':', ',', ' ')
            if (content.isNotBlank()) return AssistantIntent.SaveNote(content)
        }
        if (text.contains("notlarımı oku") || text.contains("notlarım neler")) return AssistantIntent.ReadNotes

        // Arama ekranı hazırlama (direkt arama başlatmaz, onay/tuş ekranını açar)
        if (text.endsWith(" ara") && !text.contains("google'da") && !text.contains("internette")) {
            val target = text.removeSuffix(" ara").trim()
            if (target.isNotBlank()) {
                return if (target.any { it.isDigit() }) AssistantIntent.PrepareCall(target)
                else AssistantIntent.FindContact(target)
            }
        }

        // Mesaj ekranı hazırlama
        if (text.startsWith("mesaj at ") || text.startsWith("sms ")) {
            val rest = text.removePrefix("mesaj at ").removePrefix("sms ").trim()
            val parts = rest.split(":", limit = 2)
            val target = parts.firstOrNull()?.trim().orEmpty()
            val body = parts.getOrNull(1)?.trim().orEmpty()
            if (target.isNotBlank()) return AssistantIntent.PrepareSms(target, body)
        }

        if (text.startsWith("lan ") || text.startsWith("cihaza gönder ") || text.startsWith("tv ")) {
            val target = text
                .removePrefix("lan ")
                .removePrefix("cihaza gönder ")
                .removePrefix("tv ")
                .trim()
            if (target.isNotBlank()) return AssistantIntent.SendLanCommand(target)
        }

        if (text.startsWith("google'da ara") || text.startsWith("internette ara")) {
            val q = text.removePrefix("google'da ara").removePrefix("internette ara").trim()
            if (q.isNotBlank()) return AssistantIntent.SearchWeb(q)
        }

        if (text.contains("http://") || text.contains("https://") || text.contains(".com") || text.contains(".org")) {
            val url = Regex("""(https?://\S+|\S+\.(com|org|net|tr)\S*)""").find(text)?.value
            if (url != null) return AssistantIntent.OpenUrl(url)
        }

        if (text.contains("rehberde") || text.contains("kişilerde") || text.contains("kişi bul")) {
            val name = text
                .replace("rehberde", "").replace("kişilerde", "").replace("kişi bul", "")
                .replace("bul", "").replace("ara", "").trim()
            if (name.isNotBlank()) return AssistantIntent.FindContact(name)
        }

        // Genişletilmiş sistem ayarları
        if (text.contains("wifi") || text.contains("wi-fi") || text.contains("kablosuz")) return AssistantIntent.OpenWifi
        if (text.contains("bluetooth")) return AssistantIntent.OpenBluetooth
        if (text.contains("geliştirici") || text.contains("developer")) return AssistantIntent.OpenSetting("developer")
        if (text.contains("erişilebilirlik") || text.contains("accessibility")) return AssistantIntent.OpenSetting("accessibility")
        if (text.contains("bildirim ayar")) return AssistantIntent.OpenSetting("notifications")
        if (text.contains("ekran ayar") || text.contains("parlaklık")) return AssistantIntent.OpenSetting("display")
        if (text.contains("güvenlik") || text.contains("şifre")) return AssistantIntent.OpenSetting("security")
        if (text.contains("pil ayar") || text.contains("batarya")) return AssistantIntent.OpenSetting("battery")
        if (text.contains("ses ayar") || text.contains("ses seviyesi")) return AssistantIntent.OpenSetting("sound")
        if (text.contains("konum ayar") || text.contains("gps")) return AssistantIntent.OpenSetting("location")
        if (text.contains("uygulama ayar") || text.contains("uygulamalar")) return AssistantIntent.OpenSetting("apps")
        if (text.contains("ayarlar")) return AssistantIntent.OpenSetting("root")

        if (text.contains("alarm")) {
            val timeRegex = Regex("""(\d{1,2})[:.\s](\d{2})""")
            val hourOnlyRegex = Regex("""(\d{1,2})""")
            val match = timeRegex.find(text)
            if (match != null) {
                val h = match.groupValues[1].toIntOrNull() ?: 8
                val m = match.groupValues[2].toIntOrNull() ?: 0
                return AssistantIntent.SetAlarm(h.coerceIn(0, 23), m.coerceIn(0, 59))
            }
            val hMatch = hourOnlyRegex.find(text)
            if (hMatch != null) {
                val h = hMatch.groupValues[1].toIntOrNull() ?: 8
                return AssistantIntent.SetAlarm(h.coerceIn(0, 23), 0)
            }
        }

        if (text.contains("zamanlayıcı") || text.contains("sayaç") || text.contains("geri sayım")) {
            val num = Regex("""(\d+)""").find(text)?.groupValues?.get(1)?.toIntOrNull()
            if (num != null) {
                val seconds = when {
                    text.contains("saat") -> num * 3600
                    text.contains("dakika") || text.contains("dk") -> num * 60
                    else -> num
                }
                return AssistantIntent.SetTimer(seconds)
            }
        }

        if (text.contains("artı") || text.contains("eksi") || text.contains("çarpı") ||
            text.contains("bölü") || text.contains("+") || text.contains("-") ||
            text.contains("x") || text.contains("/")
        ) {
            return AssistantIntent.Calculate(text)
        }

        if (text.endsWith("aç") || text.endsWith("uygulamasını aç") || text.startsWith("aç ")) {
            val appName = text
                .removePrefix("aç ")
                .removeSuffix("uygulamasını aç")
                .removeSuffix("uygulamasini aç")
                .removeSuffix("aç")
                .replace("'ı", "").replace("'i", "").replace("'u", "").replace("'ü", "")
                .trim()
            if (appName.isNotBlank()) return AssistantIntent.OpenApp(appName)
        }

        return AssistantIntent.Unknown(input)
    }
}
