# Sağlık Dostum doğrulaması

## 0.10.0-beta.3

- İmzalı ARM64 tam APK 2.745.960.688 bayt. SHA-256 özeti `a0e4827f8b5818967f27a2795c5a89637c36eec0fe13de6de548dd9949c50efb`. Önceki beta ile aynı imza sertifikası kullanıldı. APK Signature Scheme v2 doğrulandı. ZIP hizası, birleşik izinler, yerel kütüphaneler ve üç modelin SHA-256 değerleri tam paket üzerinden kontrol edildi. İnternet izni yok.
- Android release derlemesi, kritik lint denetimi, 11 JVM testi ve 3 Robolectric arayüz testi geçti. Testler ilk ekranda dosya seçimi bulunmadığını, çevrimdışı koşulların açıldığını, denetimleri ve ayarları sınar. Arayüz testlerinde kurulumun bittiği ve mikrofon izninin verildiği durumlar ayrıca canlandırılır.
- Masaüstünde yapay Türkçe soru → Whisper Base → MedGemma → DFKI denemesi geçti. “Türkiye'nin başkenti neresidir?” sorusunda metne dönüşüm hatasına rağmen model Ankara yanıtını üretti. DFKI ses çıktısı 108.032 örnek. Bu deneme fiziksel telefonda gerçek mikrofonu veya telaffuz kalitesini doğrulamaz.

[Android 11 çevrimdışı kurulum sınaması](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/actions/runs/49031847588) geçti. ARM64 çevirili emülatörde Wi-Fi ve mobil veri kapalıyken paket kuruldu. Testte Android mikrofon izni kurulum sırasında adb ile verildi. Koşullar onaylandı, otomatik hazırlık sonrası “Konuş” görüldü. Uzun basarak ayarlardaki erkek sesi denendi. DFKI tamamlanma bildirimi denetlendi. Uygulama zorla durdurulup açıldığında yeniden “Konuş” ekranına ulaşıldı. Canlı mikrofonla Android üzerinde sohbet, fiziksel Xiaomi 11T ve bu sürüme yerinde güncelleme ayrıca doğrulanmalıdır.

## 0.9.0-beta.2

- İmzalı ARM64 sürüm paketi, Android 9 ve üstü. Hedef Xiaomi 11T. İşlemci ARMv8.2-A dot product desteği gerektirir.
- 14 test geçti. Üç Robolectric testi, gerçek Compose ekranında ilk kurulum ve ayarları, ses kontrollerini, uzun basarak ayarlara geçişi ve tercihlerin yeniden okunmasını sınadı. Bazı konuşma durumları testte doğrudan seçildi. Bu ekran testleri telefonda sesli görüşme yapıldığı anlamına gelmez.
- Diğer 11 JVM testi geçti. Sessizlik ve altyazı kaynaklı hatalar, ilaç ve olumsuzluk örnekleri, acil ifadeler, bağlam ve yanıt sınırları, yanlış dosya reddi ve Whisper bütünlüğü sınandı. Bu örnekler klinik geçerlilik göstermez.
- Gradle release derlemesi ve kritik Android lint kontrolü geçti. APK imzası, 16 KB zip hizası, ses varlıkları, yerel kütüphaneler ve birleşik izinler doğrulandı. Uygulamada INTERNET izni yok.
- İmzalama sertifikasının SHA-256 özeti `6736a82e90f437bae3757671702db1df53fd8343ac2c01dbc7253093cba66fed`.
- Kullanıcı tarafından içe aktarılan MedGemma dosyasının SHA-256 özeti `b31becdf4f39561800505514cce67681604fe449d04dd35c8c92fd7848c6d7bd`. Farklı bir GGUF kabul edilmez.
- Hazır ses eSpeak NG, ek ses DFKI. Türkçe ses testlerinde sözcük ve ek hataları görüldü. Bir beta denemesi tıbbi karar için güvenilir değildir.

## Android 11 üzerinde kurulum ve sürüm yükseltme

[GitHub Actions test kaydı](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/actions/runs/49030085200) başarılı. Yayımlanan APK’lar yeniden indirildi ve SHA-256 değerleri denetlendi. Wi-Fi ve mobil veri kapatıldı. ARM64 çevirisi destekli x86_64 Android 11 emülatöründe önce 0.8.0-beta.1 kuruldu, sonra 0.9.0-beta.2 aynı paketin üzerine yüklendi. Her iki açılışta sürüm ve kurulum ekranı kontrol edildi. Son sürümde “Erkek sesini dene” düğmesine dokunuldu ve “Ses denemesi bitti.” sonucu doğrulandı. Bu test kulaktan ses kalitesini, GGUF içe aktarmayı, canlı mikrofonu veya fiziksel cihaz hızını ölçmez.

GitHub’dan indirilen 0.9.0-beta.2 dosyası yerel APK ile bayt bayt eşleşti. Boyutu 192.833.592 bayt, SHA-256 değeri `88e806e8985b311fce549e812cf11a0156bd815f26bb8af6e1f853503630e309`.

## Bilgisayarda bileşen testleri

Linux üstünde aynı JNI kaynaklarıyla gerçek GGUF yükleme, Türkçe yanıt üretimi, iptal ve sonraki yanıt doğrulandı. Dört metin, iki ses ve iki açılışta 16 ses üretimi denendi. Sesli soru, Whisper Base, MedGemma ve eSpeak NG birlikte çalıştı. “Türkiye'nin başkenti neresidir?” sorusunda transkripsiyon hatasına rağmen yanıt “Türkiye'nin başkenti Ankara'dır.” oldu. Diğer bir örnekte “sesimi” yerine “sesini” duyuldu. Masaüstü testinde bir işlemi dışarıdan sonlandırırken yerel hata kaydı oluştu. Dört örnek, uygulama içi iptal ve eksik dosya denemesi yeniden çalıştırıldığında tamamlandı. Bunlar ARM64 cihaz ölçümü değildir.

## Fiziksel cihazda bekleyen kontroller

1. İlk kurulumdan sonra uçak modunu açın, Wi-Fi'ı kapatın. Telefonu yeniden başlatın. Uygulama model seçimi istemeden açılmalı.
2. “Uyku nedir?” diye sorun. Yanıtı dinlerken durdurun. Tekrar dinle aynı sesi baştan vermeli.
3. Arada iki saniye durarak soru sorun. Sessiz kalıp yeniden deneyin. Televizyon açıkken anlaşılırlığı ölçün.
4. Kulaklığı çıkarın, ekranı kilitleyin, uygulamayı arka plana alın ve gelen çağrıyı deneyin. Özel sesler kendiliğinden devam etmemeli.
5. En büyük yazı boyutunda ve TalkBack ile kontrolleri deneyin. On tur boyunca ilk ses gecikmesi, ısı, bellek baskısı ve kapanmaları gözleyin.
6. Önceki betanın üzerine güncelleyip modelin, sesin ve tercihlerin kaldığını doğrulayın. Ayarlardaki sürümü kontrol edin.

Gerçek Xiaomi 11T üzerinde bu kontroller tamamlanmadan sürüm beta olarak işaretlenir.
