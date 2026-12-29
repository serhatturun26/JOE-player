# ATLAS AI V2.1 Hybrid — Gemini + Qwen

Android 12+ arm64-v8a kişisel sesli yapay zekâ asistanı.

## Özellikler

- Google Gemini yapay zekâ bağlantısı
- Qwen3 0.6B çevrimdışı yapay zekâ
- Mavi animasyonlu enerji küresi
- Türkçe sesli sohbet
- Şifreli yerel hafıza
- Telefon komutları
- Ses tonu ayarlama
- GitHub Actions APK derleme

## GitHub kurulumu

1. Mevcut V2.0 dosyalarını güncelle.
2. GitHub Actions bölümünü aç.
3. ATLAS AI Hybrid - Android APK seç.
4. Başarılı derlemeyi aç.
5. Artifacts bölümünden APK arşivini indir.
6. ZIP içindeki app-debug.apk dosyasını kur.

Eski APK imzası farklıysa güncelleme yüklenmeyebilir.
Eski uygulamayı kaldırmak yerel hafızayı, ayarları
ve uygulamadaki model kopyasını siler.

## Gemini sunucusu

1. https://dashboard.render.com adresine gir.
2. GitHub hesabını bağla.
3. New > Blueprint seç.
4. ATLAS AI deposunu seç.
5. render.yaml dosyasını kullan.
6. GEMINI_API_KEY alanına Google Gemini API anahtarını gir.
7. GEMINI_MODEL varsayılan değerini kullan.
8. ATLAS_TOKEN otomatik oluşturulur.
9. Free planı kontrol et ve Deploy Blueprint seç.

API anahtarını kaynak koda veya GitHub'a yazma.

## Android Gemini bağlantısı

ATLAS AI > Ayarlar > Gemini seç.

Sunucu adresi:
https://senin-sunucun.onrender.com/chat

ATLAS_TOKEN:
Render tarafından oluşturulan erişim kodu.

Kaydet ve sohbeti başlat.

Gemini modunda yerel model indirmek gerekmez.

## Çevrimdışı kullanım

Ayarlar > Qwen Offline seç.

Model indirme adresi:

https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B.litertlm

Model yaklaşık 614 MB boyutundadır.

İndirilen model dosyasını ATLAS ayarlarından seç.

Yerel model için API anahtarı veya sunucu gerekmez.
Model performansı telefonun işlemcisine ve RAM'ine bağlıdır.

## Gizlilik

Gemini modunda yeni sorular sunucu ve Google'a gönderilir.
Geçmiş paylaşımı varsayılan olarak kapalıdır.
İsteğe bağlı açılırsa son 16 mesaj paylaşılabilir.

API anahtarı yalnız Render ortam değişkenlerinde saklanır.
Android uygulamasında yalnız erişim kodu bulunur.

Sohbet geçmişi Android Keystore ile şifrelenir.

Türkçe ses tanıma ve sesli yanıt için cihazın
çevrimdışı Türkçe dil paketlerinin kurulu olması gerekir.

Sürekli arka plan dinleme ve Gemini Live ses akışı yoktur.

## Testler

Altı Python sunucu testi çalıştırılmıştır.
Gerçek Gemini API bağlantısı kullanıcı kurulumu gerektirir.
Android APK derlemesi ve cihaz testi henüz doğrulanmamıştır.

## Kaynaklar

https://aistudio.google.com/docs/api-key
https://render.com/docs/infrastructure-as-code
https://render.com/docs/free
