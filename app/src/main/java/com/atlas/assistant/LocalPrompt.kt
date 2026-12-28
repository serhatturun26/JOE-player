package com.atlas.assistant

object LocalPrompt {
    fun build(config: Config, messages: List<Message>): String {
        val latest = messages.lastOrNull()?.text.orEmpty().take(800)
        val history = if (config.remember) messages.dropLast(1).takeLast(4) else emptyList()
        return buildString {
            append("Sen ATLAS adlı kişisel asistansın. Sadece Türkçe, doğru ve kısa cevap ver. ")
            append("Emin değilsen söyle. İnternetin yok. Telefon komutlarını uygulama yapar. ")
            append("Kullanıcının adı: ").append(config.name.take(50)).append(".\n")
            if (history.isNotEmpty()) {
                append("Önceki sohbet (bağlam):\n")
                history.forEach { message ->
                    append(if (message.role == "user") "Kullanıcı: " else "Atlas: ")
                    append(message.text.take(220)).append('\n')
                }
            }
            append("Son soru: ").append(latest).append("\n/no_think")
        }
    }

    fun clean(raw: String): String {
        return raw.replace(Regex("<think>.*?</think>", RegexOption.DOT_MATCHES_ALL), "")
            .substringAfterLast("</think>")
            .substringBefore("<think>")
            .replace(Regex("</?think>"), "")
            .trim()
            .take(4000)
    }
}
