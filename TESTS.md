# Sağlık Dostum doğrulaması

## 0.9.0-beta.2

- İmzalı ARM64 sürüm paketi, Android 9 ve üstü. Hedef Xiaomi 11T. İşlemci ARMv8.2-A dot product desteği gerektirir.
- 14 test geçti. Üç Robolectric testi, gerçek Compose ekranında ilk kurulum ve ayarları, ses kontrollerini, uzun basarak ayarlara geçişi ve tercihlerin yeniden okunmasını sınadı. Bazı konuşma durumları testte doğrudan seçildi. Bu ekran testleri telefonda sesli görüşme yapıldığı anlamına gelmez.
- Diğer 11 JVM testi geçti. Sessizlik ve altyazı kaynaklı hatalar, ilaç ve olumsuzluk örnekleri, acil ifadeler, bağlam ve yanıt sınırları, yanlış dosya reddi ve Whisper bütünlüğü sınandı. Bu örnekler klinik geçerlilik göstermez.
- Gradle release derlemesi ve kritik Android lint kontrolü geçti. APK imzası, 16 KB zip hizası, ses varlıkları, yerel kütüphaneler ve birleşik izinler doğrulandı. Uygulamada INTERNET izni yok.
- İmzalama sertifikasının SHA-256 özeti `6736a82e90f437bae3757671702db1df53fd8343ac2c01dbc7253093cba66fed`.
- Kullanıcı tarafından içe aktarılan MedGemma dosyasının SHA-256 özeti `b31becdf4f39561800505514cce67681604fe449d04dd35c8c92fd7848c6d7bd`. Farklı bir GGUF kabul edilmez.
- Hazır ses eSpeak NG, ek ses DFKI. Türkçe ses testlerinde sözcük ve ek hataları görüldü. Bir beta denemesi tıbbi karar için güvenilir değildir.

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
