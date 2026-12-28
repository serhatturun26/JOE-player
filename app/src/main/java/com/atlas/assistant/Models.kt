package com.atlas.assistant

import java.text.Normalizer
import java.util.Locale

enum class Phase(val label: String) {
    READY("Atlas hazır"),
    LISTENING("Seni dinliyorum"),
    THINKING("Düşünüyorum"),
    SPEAKING("Konuşuyorum")
}

data class Message(
    val role: String,
    val text: String
)

data class Config(
    val name: String = "Serhat",
    val endpoint: String = "",
    val token: String = "",
    val remember: Boolean = true,
    val voice: Boolean = true,
    val pitch: Float = 1.0f
)

object CommandParser {

    fun normalize(raw: String): String {
        val s = Normalizer.normalize(
            raw.lowercase(Locale.forLanguageTag("tr-TR")),
            Normalizer.Form.NFD
        )
            .replace(Regex("\\p{M}+"), "")
            .replace('ı', 'i')
            .replace(Regex("[^a-z0-9+ ]"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")

        return s.replace(Regex("^(hey atlas|atlas)[, ]+"), "")
    }

    fun parse(raw: String): String? {
        val s = normalize(raw)

        return when (s) {
            "saat kac", "saati soyle" -> "time"

            "bugun gunlerden ne",
            "bugunun tarihi",
            "tarih ne",
            "bugun ayin kaci" -> "date"

            "pil durumu",
            "sarjim kac",
            "pil kac",
            "sarj kac" -> "battery"

            "feneri ac",
            "el fenerini ac",
            "fener ac" -> "torch_on"

            "feneri kapat",
            "el fenerini kapat",
            "fener kapat" -> "torch_off"

            "ayarlari ac",
            "telefon ayarlarini ac" -> "settings"

            "wifi ayarlarini ac",
            "wi fi ayarlarini ac",
            "wifi ac" -> "wifi"

            "bluetooth ayarlarini ac",
            "bluetooth ac" -> "bluetooth"

            "kamerayi ac",
            "kamera ac" -> "camera"

            "youtube ac",
            "youtube u ac" -> "youtube"

            "google ac",
            "tarayiciyi ac" -> "browser"

            "hesap makinesini ac",
            "hesap makinesi ac" -> "calculator"

            "telefonu ac",
            "arama ekranini ac" -> "dial"

            "neler yapabilirsin",
            "komutlar",
            "yardim" -> "help"

            else -> {
                val number = Regex(
                    "^(?:ara |telefon et )([+0-9 ]{3,20})$"
                ).matchEntire(s)?.groupValues?.get(1)

                if (
                    number != null &&
                    number.count { it.isDigit() } in 3..15 &&
                    number.count { it == '+' } <= 1 &&
                    (!number.contains('+') || number.startsWith('+'))
                ) {
                    "dial:" + number.replace(" ", "")
                } else {
                    null
                }
            }
        }
    }
}
