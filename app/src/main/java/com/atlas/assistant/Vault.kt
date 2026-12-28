package com.atlas.assistant

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class Vault(context: Context) {

    private val prefs = context.getSharedPreferences(
        "atlas_vault",
        Context.MODE_PRIVATE
    )

    private val alias = "atlas.local.aes.v1"

    var warning: String? = null
        private set

    private fun key(): SecretKey {

        val store = KeyStore.getInstance(
            "AndroidKeyStore"
        ).apply {
            load(null)
        }

        return (store.getKey(alias, null) as? SecretKey)
            ?: KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                "AndroidKeyStore"
            ).apply {

                init(
                    KeyGenParameterSpec.Builder(
                        alias,
                        KeyProperties.PURPOSE_ENCRYPT or
                            KeyProperties.PURPOSE_DECRYPT
                    )
                        .setBlockModes(
                            KeyProperties.BLOCK_MODE_GCM
                        )
                        .setEncryptionPaddings(
                            KeyProperties.ENCRYPTION_PADDING_NONE
                        )
                        .setKeySize(256)
                        .build()
                )

            }.generateKey()
    }

    private fun read(name: String): String? = try {

        prefs.getString(name, null)?.let { encoded ->

            val fields = encoded.split(":")

            val cipher = Cipher.getInstance(
                "AES/GCM/NoPadding"
            )

            cipher.init(
                Cipher.DECRYPT_MODE,
                key(),
                GCMParameterSpec(
                    128,
                    Base64.decode(
                        fields[0],
                        Base64.NO_WRAP
                    )
                )
            )

            cipher.updateAAD(
                name.toByteArray(Charsets.UTF_8)
            )

            String(
                cipher.doFinal(
                    Base64.decode(
                        fields[1],
                        Base64.NO_WRAP
                    )
                ),
                Charsets.UTF_8
            )
        }

    } catch (_: Exception) {

        warning = "Yerel kayıt okunamadı. Ayarları yeniden kaydedebilirsin."
        null
    }

    private fun write(
        name: String,
        value: String
    ): Boolean = try {

        val cipher = Cipher.getInstance(
            "AES/GCM/NoPadding"
        )

        cipher.init(
            Cipher.ENCRYPT_MODE,
            key()
        )

        cipher.updateAAD(
            name.toByteArray(Charsets.UTF_8)
        )

        val bytes = cipher.doFinal(
            value.toByteArray(Charsets.UTF_8)
        )

        prefs.edit()
            .putString(
                name,
                Base64.encodeToString(
                    cipher.iv,
                    Base64.NO_WRAP
                ) + ":" +
                    Base64.encodeToString(
                        bytes,
                        Base64.NO_WRAP
                    )
            )
            .apply()

        true

    } catch (_: Exception) {

        warning = "Şifreli yerel kayıt yapılamadı."
        false
    }

    fun config(): Config = try {

        val j = JSONObject(
            read("config") ?: "{}"
        )

        Config(
            j.optString("name", "Serhat"),
            j.optString("endpoint"),
            j.optString("token"),
            j.optBoolean("remember", true),
            j.optBoolean("voice", true),
            j.optDouble("pitch", 1.0)
                .toFloat()
                .coerceIn(0.7f, 1.4f)
        )

    } catch (_: Exception) {
        Config()
    }

    fun saveConfig(c: Config): Boolean = write(
        "config",
        JSONObject()
            .put("name", c.name)
            .put("endpoint", c.endpoint)
            .put("token", c.token)
            .put("remember", c.remember)
            .put("voice", c.voice)
            .put("pitch", c.pitch.toDouble())
            .toString()
    )

    fun history(): List<Message> = try {

        val a = JSONArray(
            read("history") ?: "[]"
        )

        (0 until a.length()).mapNotNull { i ->

            val j = a.optJSONObject(i)
                ?: return@mapNotNull null

            val r = j.optString("role")

            if (
                r == "user" ||
                r == "assistant"
            ) {
                Message(
                    r,
                    j.optString("text")
                )
            } else {
                null
            }

        }.takeLast(60)

    } catch (_: Exception) {
        emptyList()
    }

    fun saveHistory(
        messages: List<Message>
    ): Boolean {

        val a = JSONArray()

        messages.takeLast(60).forEach {

            a.put(
                JSONObject()
                    .put("role", it.role)
                    .put("text", it.text)
            )
        }

        return write(
            "history",
            a.toString()
        )
    }

    fun clearHistory() {

        prefs.edit()
            .remove("history")
            .apply()
    }
}
