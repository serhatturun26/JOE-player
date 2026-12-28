package com.atlas.assistant

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.StatFs
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.security.MessageDigest

/**
 * Offline, CPU-only inference. No HTTP client, API key, network permission or proxy.
 * The only accepted model is the verified public LiteRT Qwen3-0.6B file.
 */
object AtlasClient {
    const val MODEL_NAME = "Qwen3-0.6B.litertlm"
    const val MODEL_URL = "https://huggingface.co/litert-community/Qwen3-0.6B/blob/main/Qwen3-0.6B.litertlm"
    private const val SHA256 = "c5f39b4191926786c3e6668b62af4d6eb15248dfc7a5348252a9b406f33f2108"
    private const val MIN_FREE_BYTES = 750_000_000L
    private const val MAX_MODEL_BYTES = 700_000_000L
    private val gate = Mutex()
    private fun model(context: Context) = File(context.filesDir, MODEL_NAME)

    fun installed(context: Context) = model(context).let { it.isFile && it.length() in 500_000_000L..MAX_MODEL_BYTES }

    suspend fun importModel(context: Context, uri: Uri, progress: (Int) -> Unit) =
        withContext(Dispatchers.IO) {
            gate.withLock {
                require(Build.SUPPORTED_64_BIT_ABIS.contains("arm64-v8a")) {
                    "Bu sürüm 64 bit ARM Android cihazı gerektirir."
                }
                require(StatFs(context.filesDir.path).availableBytes >= MIN_FREE_BYTES) {
                    "En az 750 MB ek boş depolama alanı gerekiyor."
                }
                val destination = model(context)
                val temp = File(context.filesDir, "atlas-model.part")
                temp.delete()
                try {
                    val digest = MessageDigest.getInstance("SHA-256")
                    val input = context.contentResolver.openInputStream(uri)
                        ?: error("Dosya açılamadı.")
                    var copied = 0L
                    input.use { stream ->
                        temp.outputStream().buffered().use { output ->
                            val buffer = ByteArray(1024 * 1024)
                            while (true) {
                                coroutineContext.ensureActive()
                                val count = stream.read(buffer)
                                if (count < 0) break
                                if (count == 0) continue
                                copied += count
                                require(copied <= MAX_MODEL_BYTES) { "Yanlış veya çok büyük model dosyası." }
                                digest.update(buffer, 0, count)
                                output.write(buffer, 0, count)
                                progress((copied * 100 / 614_000_000L).toInt().coerceIn(0, 99))
                            }
                        }
                    }
                    val actual = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xFF) }
                    require(actual == SHA256) {
                        "Model doğrulanamadı. Rehberdeki Qwen3-0.6B.litertlm dosyasını yeniden indir."
                    }
                    coroutineContext.ensureActive()
                    check(temp.renameTo(destination)) { "Model dosyası kaydedilemedi." }
                    progress(100)
                } finally {
                    temp.delete()
                }
            }
        }

    suspend fun removeModel(context: Context) = withContext(Dispatchers.IO) {
        gate.withLock {
            val file = model(context)
            if (file.exists()) check(file.delete()) { "Model silinemedi." }
        }
    }

    suspend fun reply(context: Context, config: Config, messages: List<Message>): String =
        withContext(Dispatchers.IO) {
            gate.withLock {
                check(installed(context)) { "Ayarlar bölümünden yerel modeli yükle." }
                val prompt = LocalPrompt.build(config, messages)
                val options = EngineConfig(
                    modelPath = model(context).absolutePath,
                    backend = Backend.CPU(),
                    maxNumTokens = 2048,
                    cacheDir = context.cacheDir.absolutePath
                )
                // Each turn has a bounded prompt and releases native RAM when complete.
                Engine(options).use { engine ->
                    engine.initialize()
                    coroutineContext.ensureActive()
                    engine.createConversation().use { chat ->
                        val generated = chat.sendMessage(prompt).toString()
                        coroutineContext.ensureActive()
                        LocalPrompt.clean(generated).ifBlank {
                            "Yanıtı tamamlayamadım. Daha kısa bir soru sorabilir misin?"
                        }
                    }
                }
            }
        }
}
