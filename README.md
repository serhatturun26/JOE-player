# ATLAS AI Offline v2.0

ATLAS AI artık çevrimdışı çalışacak şekilde yeniden yapılandırıldı. Android 12+ ve arm64-v8a cihazlar için Kotlin, Jetpack Compose ve yerel LiteRT-LM CPU motoru kullanır. Önceki mavi enerji küresi arayüzü, telefon komutları ve Keystore ile şifreli sohbet hafızası korunmuştur.

**API anahtarı, Render sunucusu ve OpenAI hesabı gerekmez.** Uygulamanın Android manifestinde INTERNET izni yoktur; model yalnız cihazda çalışır. Model dosyası bir kez tarayıcıyla indirilip Android dosya seçicisiyle aktarılır. Wi-Fi, YouTube ve tarayıcı açma komutları dış uygulamaları açar; bu uygulamaların ağ kullanımı ayrı bir konudur.

## GitHub APK

1. Tam ZIP içeriğini kök dizine çıkar; GitHub deposunda klasör yollarını koru. Mevcut v1 deponu güncelleyeceksen birlikte verilen GitHub Güncelleme Rehberi içindeki yolların dosyalarını tamamen değiştir.
2. V1'den kalan server/, Dockerfile, render.yaml ve .dockerignore artık gerekli değildir; istersen kaldır. Eski Render hizmetini kullanmıyorsan ayrıca Render panelinden durdur/sil.
3. En son .github/workflows/android.yml dosyasını güncelle.
4. GitHub Actions > ATLAS AI Offline - Android APK > son başarılı çalışma > Artifacts > ATLAS-AI-v2.0-Offline-debug arşivini indir, içindeki app-debug.apk'yı kur.
5. Debug APK imzası önceki derlemeyle aynı değilse, Android güncellemeyi reddedebilir. Bu durumda eski uygulamayı kaldırıp yeniden kurmak gerekir; önceki yerel sohbet ve ayarlar silinir.

## Model yükleme

1. [Qwen3-0.6B.litertlm model dosyası](https://huggingface.co/litert-community/Qwen3-0.6B/blob/main/Qwen3-0.6B.litertlm) sayfasını Android tarayıcısında açıp Download düğmesine bas. Direkt dosya: https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B.litertlm
2. Yaklaşık 614 MB dosyanın tamamen inmesini bekle. İndirme + uygulamaya kopya + çalışma önbelleği için en az 1.5-2 GB boş depolama önerilir. Model ağırlıkları ZIP veya APK içinde değildir.
3. ATLAS AI Offline > Ayarlar > Model dosyasını seç. İndirilenler içinden tam adı Qwen3-0.6B.litertlm olan dosyayı seç. Uygulama SHA-256 ile model dosyasını doğrulayıp özel depolama dizinine kopyalar.
4. Aktarma bitince ana ekranda "Çevrimdışı model hazır" görünecek. İlk soru olarak "Kendini tanıt" yaz. Modeli açma ve yanıt üretme zaman alabilir. Uçak modunda metin sohbetini dene.
5. Ayarlar > Modeli sil ile uygulamadaki kopyayı kaldırabilirsin. İndirilenler dosyası ve sohbet hafızası ayrı kalır.

**Yalnız bu doğrulanmış model sürümü kabul edilir.** SHA-256: c5f39b4191926786c3e6668b62af4d6eb15248dfc7a5348252a9b406f33f2108. Model kaynağı dosyasını ileride güncellerse yeni hash için kodun güncellenmesi gerekir. Farklı modeller desteklenmez.

## Ses ve telefon

- Mikrofon yalnız kullanıcı dokununca açılır. Android 12+ üzerindeki cihaz içi SpeechRecognizer kullanılır; çevrimiçi tanımaya otomatik geçilmez. Cihazın on-device Türkçe tanıma desteği yoksa metin sohbetini kullan.
- Türkçe seslendirme için Android TTS motorunda çevrimdışı Türkçe ses yüklenmiş olmalıdır. Türkçe çevrimdışı ses yoksa yazılı konuşma kullanılabilir.
- Yerel telefon komutları (saat/pil/fener, ayarlar, kamera, arama ekranı) model olmadan çalışır. Arama ekranı açılır, arama otomatik başlatılmaz. Bluetooth ve Wi-Fi ayarları açılır; sessizce değiştirilmez.
- Yapay zekâ çıktısından telefon komutu çalıştırılmaz.
- Model küçük olduğu için karmaşık Türkçe ve genel bilgi sorularında yanlış veya yavaş yanıt verebilir. Canlı internet araması, ekran kapalı uyandırma ve kesintisiz dinleme yoktur.

## Teknik yapı

- LiteRT-LM Android 0.16.1, CPU backend, Kotlin 2.3.21, AGP 8.13.2, Gradle 8.13, JDK 17, compile SDK 36.
- Son 60 mesaj şifreli yerel hafızaya kaydedilir. Modele en fazla 4 yakın geçmiş mesajı ve son soru verilir; hafıza kapalıysa yalnız son soru verilir. Model bağlamı sınırlıdır (2048 token).
- Ağ kütüphanesi kullanılmaz. Model yükleme ve çıkarım arka plandadır; her yanıt sonrası motor kapatılır ve native RAM serbest bırakılır. Yanıtlar tek parça döner.
- Modelin mevcut lisansı ve teknik bilgisi: https://huggingface.co/litert-community/Qwen3-0.6B
- LiteRT-LM Kotlin API: https://github.com/google-ai-edge/LiteRT-LM/blob/main/docs/api/kotlin/getting_started.md

## Test durumu

Kaynak dosya yapısı, XML ve YAML kontrol edilmiştir. Android SDK ve Gradle bu çalışma ortamında bulunmadığından APK derlemesi, gerçek model çıkarımı ve cihaz üzerinde Türkçe ses kalitesi doğrulanmadı. GitHub Actions derlemesi ve fiziksel cihaz testi gerekir. CPU hızı, RAM ve native kütüphane uyumluluğu telefona göre değişir.
