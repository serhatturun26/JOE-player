package com.atlas.assistant

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.MediaStore
import android.provider.Settings
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class PhoneCommands(
    private val context: Context
) {

    private val locale = Locale.forLanguageTag("tr-TR")

    fun execute(command: String): String = try {

        when (command) {

            "time" -> {

                "Saat şu an " +
                    LocalDateTime.now().format(
                        DateTimeFormatter.ofPattern(
                            "HH:mm",
                            locale
                        )
                    ) + "."
            }

            "date" -> {

                "Bugün " +
                    LocalDateTime.now().format(
                        DateTimeFormatter.ofPattern(
                            "d MMMM yyyy EEEE",
                            locale
                        )
                    ) + "."
            }

            "battery" -> {

                val value = requireNotNull(
                    context.getSystemService(
                        BatteryManager::class.java
                    )
                ).getIntProperty(
                    BatteryManager.BATTERY_PROPERTY_CAPACITY
                )

                if (value in 0..100) {

                    "Pil seviyen yüzde $value."

                } else {

                    "Pil seviyesi okunamadı."
                }
            }

            "torch_on", "torch_off" -> {

                val camera = requireNotNull(
                    context.getSystemService(
                        CameraManager::class.java
                    )
                )

                val id = camera.cameraIdList.firstOrNull {

                    camera.getCameraCharacteristics(it)
                        .get(
                            CameraCharacteristics.FLASH_INFO_AVAILABLE
                        ) == true
                }

                if (id == null) {

                    "Bu cihazda erişilebilir el feneri yok."

                } else {

                    camera.setTorchMode(
                        id,
                        command == "torch_on"
                    )

                    if (command == "torch_on") {

                        "El fenerini açtım."

                    } else {

                        "El fenerini kapattım."
                    }
                }
            }

            "settings" -> launch(
                Intent(Settings.ACTION_SETTINGS),
                "Telefon ayarlarını açıyorum."
            )

            "wifi" -> launch(
                Intent(Settings.ACTION_WIFI_SETTINGS),
                "Wi-Fi ayarlarını açıyorum."
            )

            "bluetooth" -> launch(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
                "Bluetooth ayarlarını açıyorum."
            )

            "camera" -> launch(
                Intent(
                    MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA
                ),
                "Kamerayı açıyorum."
            )

            "browser" -> launch(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com")
                ),
                "Tarayıcıyı açıyorum."
            )

            "youtube" -> launch(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.youtube.com")
                ),
                "YouTube'u açıyorum."
            )

            "calculator" -> launch(
                Intent.makeMainSelectorActivity(
                    Intent.ACTION_MAIN,
                    Intent.CATEGORY_APP_CALCULATOR
                ),
                "Hesap makinesini açıyorum."
            )

            "dial" -> launch(
                Intent(Intent.ACTION_DIAL),
                "Arama ekranını açıyorum."
            )

            "help" -> {

                "Saat kaç? Şarjım kaç? " +
                    "Feneri aç veya kapat. " +
                    "Kamerayı aç. Ayarları aç. " +
                    "Wi-Fi ayarlarını aç. " +
                    "Bluetooth ayarlarını aç. " +
                    "YouTube aç. Hesap makinesini aç. " +
                    "Ara 0555… " +
                    "Komutlar için internet gerekmez."
            }

            else -> {

                if (command.startsWith("dial:")) {

                    launch(
                        Intent(
                            Intent.ACTION_DIAL,
                            Uri.fromParts(
                                "tel",
                                command.removePrefix("dial:"),
                                null
                            )
                        ),
                        "Numarayı arama ekranına yazdım. Aramayı sen başlatabilirsin."
                    )

                } else {

                    "Bu komutu tanımıyorum."
                }
            }
        }

    } catch (_: SecurityException) {

        "Android bu işlem için izin vermedi."

    } catch (_: Exception) {

        "Bu işlem cihazında şu anda kullanılamıyor."
    }

    private fun launch(
        intent: Intent,
        reply: String
    ): String {

        context.startActivity(
            intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
            )
        )

        return reply
    }
}
