package com.atlas.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

class MainActivity : ComponentActivity() {

    private lateinit var vault: Vault
    private lateinit var phone: PhoneCommands

    private var config by mutableStateOf(Config())

    private var messages by mutableStateOf<List<Message>>(
        emptyList()
    )

    private var phase by mutableStateOf(Phase.READY)
    private var level by mutableFloatStateOf(0f)
    private var notice by mutableStateOf("")

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null

    private var ttsReady = false
    private var utteranceId: String? = null
    private var pendingTorch: String? = null

    private val microphone = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->

        if (granted) {
            startListening()
        } else {
            notice = "Sesli sohbet için mikrofon izni gerekli. Yazmaya devam edebilirsin."
        }
    }

    private val camera = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->

        val cmd = pendingTorch
        pendingTorch = null

        if (cmd != null) {
            finishReply(
                if (granted)
                    phone.execute(cmd)
                else
                    "El feneri için kamera erişimi verilmedi."
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        vault = Vault(this)
        phone = PhoneCommands(this)

        config = vault.config()

        messages = if (config.remember) {
            vault.history()
        } else {
            emptyList()
        }

        notice = vault.warning.orEmpty()

        tts = TextToSpeech(this) { status ->

            runOnUiThread {

                val engine = tts ?: return@runOnUiThread

                if (status == TextToSpeech.SUCCESS) {

                    val availability = engine.setLanguage(
                        Locale.forLanguageTag("tr-TR")
                    )

                    ttsReady =
                        availability != TextToSpeech.LANG_MISSING_DATA &&
                        availability != TextToSpeech.LANG_NOT_SUPPORTED

                    engine.setOnUtteranceProgressListener(
                        object : UtteranceProgressListener() {

                            override fun onStart(id: String?) {

                                runOnUiThread {

                                    if (id == utteranceId) {
                                        phase = Phase.SPEAKING
                                    }
                                }
                            }

                            override fun onDone(id: String?) {
                                endVoice(id)
                            }

                            @Deprecated("Legacy TTS callback")
                            override fun onError(id: String?) {
                                endVoice(id, true)
                            }

                            override fun onError(
                                id: String?,
                                errorCode: Int
                            ) {
                                endVoice(id, true)
                            }
                        }
                    )
                }
            }
        }

        setContent {

            AtlasTheme {

                AtlasScreen(
                    config = config,
                    messages = messages,
                    phase = phase,
                    level = level,
                    notice = notice,
                    onSend = ::send,
                    onMic = ::micPressed,
                    onStop = ::stopVoice,
                    onSave = ::saveSettings,
                    onClear = {

                        if (phase != Phase.THINKING) {

                            cancelListening()
                            stopVoice()

                            messages = emptyList()

                            vault.clearHistory()

                            notice = "Sohbet geçmişi silindi."
                        }
                    }
                )
            }
        }
    }

    private fun saveSettings(c: Config) {

        if (phase == Phase.THINKING) return

        if (!c.voice) {
            stopVoice()
        }

        config = c

        val saved = vault.saveConfig(c)

        if (!c.remember) {
            vault.clearHistory()
        } else {
            vault.saveHistory(messages)
        }

        notice = if (saved) {
            "Ayarlar kaydedildi."
        } else {
            vault.warning.orEmpty()
        }
    }

    private fun micPressed() {

        when (phase) {

            Phase.THINKING -> return

            Phase.LISTENING -> {
                recognizer?.stopListening()
                return
            }

            Phase.SPEAKING -> stopVoice()

            Phase.READY -> Unit
        }

        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        ) {

            startListening()

        } else {

            microphone.launch(
                Manifest.permission.RECORD_AUDIO
            )
        }
    }

    private fun startListening() {

        if (phase != Phase.READY) return

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {

            notice = "Cihazında ses tanıma hizmeti yok. Android ses tanıma hizmetini etkinleştir."

            return
        }

        notice = ""

        cancelListening()

        phase = Phase.LISTENING

        try {

            val sr = SpeechRecognizer.createSpeechRecognizer(
                this
            )

            recognizer = sr

            sr.setRecognitionListener(
                object : RecognitionListener {

                    override fun onReadyForSpeech(
                        params: Bundle?
                    ) {

                        if (recognizer === sr) {
                            level = 0.15f
                        }
                    }

                    override fun onBeginningOfSpeech() = Unit

                    override fun onRmsChanged(rmsdB: Float) {

                        if (recognizer === sr) {

                            level = (
                                (rmsdB + 2f) / 12f
                            ).coerceIn(0f, 1f)
                        }
                    }

                    override fun onBufferReceived(
                        buffer: ByteArray?
                    ) = Unit

                    override fun onEndOfSpeech() {

                        if (recognizer === sr) {
                            level = 0f
                        }
                    }

                    override fun onError(error: Int) {

                        if (recognizer !== sr) return

                        cancelListening()

                        notice = when (error) {

                            SpeechRecognizer.ERROR_NO_MATCH,
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                "Seni duyamadım. Mikrofonla yeniden deneyebilirsin."

                            SpeechRecognizer.ERROR_NETWORK,
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Ses tanıma ağ bağlantısı gerektirebilir."

                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                "Mikrofon izni gerekli."

                            else ->
                                "Ses tanıma şu anda kullanılamıyor. Tekrar dene."
                        }
                    }

                    override fun onResults(results: Bundle?) {

                        if (recognizer !== sr) return

                        val text = results
                            ?.getStringArrayList(
                                SpeechRecognizer.RESULTS_RECOGNITION
                            )
                            ?.firstOrNull()
                            .orEmpty()

                        cancelListening()

                        if (text.isNotBlank()) {

                            send(text)

                        } else {

                            notice = "Bir kelime algılanmadı."
                        }
                    }

                    override fun onPartialResults(
                        partialResults: Bundle?
                    ) = Unit

                    override fun onEvent(
                        eventType: Int,
                        params: Bundle?
                    ) = Unit
                }
            )

            sr.startListening(

                Intent(
                    RecognizerIntent.ACTION_RECOGNIZE_SPEECH
                ).apply {

                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )

                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE,
                        "tr-TR"
                    )

                    putExtra(
                        RecognizerIntent.EXTRA_MAX_RESULTS,
                        1
                    )
                }
            )

        } catch (_: Exception) {

            cancelListening()

            notice = "Mikrofon başlatılamadı."
        }
    }

    private fun cancelListening() {

        val old = recognizer

        recognizer = null

        old?.cancel()
        old?.destroy()

        level = 0f

        if (phase == Phase.LISTENING) {
            phase = Phase.READY
        }
    }

    private fun send(raw: String) {

        val text = raw.trim().take(4000)

        if (
            text.isEmpty() ||
            phase == Phase.THINKING
        ) return

        cancelListening()
        stopVoice()

        notice = ""

        append(
            Message("user", text)
        )

        phase = Phase.THINKING

        val command = CommandParser.parse(text)

        if (command != null) {

            if (
                command.startsWith("torch_") &&
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.CAMERA
                ) != PackageManager.PERMISSION_GRANTED
            ) {

                pendingTorch = command

                camera.launch(
                    Manifest.permission.CAMERA
                )

            } else {

                finishReply(
                    phone.execute(command)
                )
            }

            return
        }

        when (CommandParser.normalize(text)) {

            "merhaba",
            "selam",
            "hey atlas",
            "atlas" -> {

                finishReply(
                    "Merhaba ${config.name.ifBlank { "dostum" }}. Atlas burada. Sana nasıl yardımcı olabilirim?"
                )

                return
            }
        }

        if (
            config.endpoint.isBlank() ||
            config.token.isBlank()
        ) {

            finishReply(
                "Gelişmiş sohbet için Ayarlar bölümünde ATLAS sunucunu bağla. Bu arada saat, pil, fener, kamera ve diğer telefon komutlarını kullanabilirsin."
            )

            return
        }

        val current = config

        val conversation = messages.toList()

        lifecycleScope.launch {

            try {

                finishReply(
                    AtlasClient.reply(
                        current,
                        conversation
                    )
                )

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                phase = Phase.READY

                notice = if (e is java.io.IOException) {

                    "Sunucuya bağlanamadım. Bağlantını ve adresi kontrol et."

                } else {

                    e.message?.take(150)
                        ?: "Yanıt alınamadı."
                }
            }
        }
    }

    private fun append(message: Message) {

        messages = (
            messages + message
        ).takeLast(60)

        if (
            config.remember &&
            !vault.saveHistory(messages)
        ) {

            notice = vault.warning.orEmpty()
        }
    }

    private fun finishReply(reply: String) {

        append(
            Message("assistant", reply)
        )

        phase = Phase.READY

        if (
            config.voice &&
            lifecycle.currentState.isAtLeast(
                androidx.lifecycle.Lifecycle.State.RESUMED
            )
        ) {

            if (!ttsReady) {

                notice = "Türkçe ses motoru hazır değil. Android metin okuma ayarlarını kontrol et."

                return
            }

            val id = UUID.randomUUID().toString()

            utteranceId = id

            tts?.setPitch(config.pitch)

            tts?.setSpeechRate(0.96f)

            phase = Phase.SPEAKING

            val result = tts?.speak(
                reply.take(
                    TextToSpeech.getMaxSpeechInputLength()
                ),
                TextToSpeech.QUEUE_FLUSH,
                null,
                id
            )

            if (result != TextToSpeech.SUCCESS) {

                endVoice(id, true)
            }
        }
    }

    private fun endVoice(
        id: String?,
        error: Boolean = false
    ) {

        runOnUiThread {

            if (
                utteranceId == null ||
                id != utteranceId
            ) return@runOnUiThread

            utteranceId = null

            if (phase == Phase.SPEAKING) {
                phase = Phase.READY
            }

            if (error) {

                notice = "Sesli yanıt okunamadı. Metin yanıtı hazır."
            }
        }
    }

    private fun stopVoice() {

        utteranceId = null

        tts?.stop()

        if (phase == Phase.SPEAKING) {

            phase = Phase.READY
        }
    }

    override fun onPause() {

        cancelListening()

        stopVoice()

        super.onPause()
    }

    override fun onDestroy() {

        cancelListening()

        stopVoice()

        tts?.shutdown()

        tts = null

        super.onDestroy()
    }
}
