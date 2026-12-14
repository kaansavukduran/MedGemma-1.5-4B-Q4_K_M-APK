# Sağlık Dostum doğrulaması

## 0.20.0-beta.14

- Android ARM64, sürüm kodu 200, 3.973.060.516 bayt. APK v2 sertifikası Beta 13 ile aynı. SHA-256 `79577549f96c729cc98c0979599f914e9581dec24f9907f0bba73e543f56dc4d`. Uygulamada internet izni yok.
- 14 JVM ve 22 Robolectric testi geçti. Deneme mikrofonuyla Dur’a dokunulduğunda görünen “Yardım” metni değişmeden gönderildi ve yerel yanıt görüntülendi. Sonradan gelen altyazı yok sayıldı. İptal önceki yanıtı korudu. Boş kayıt ve sessizlik ayarının kaydedilmesi de denendi.
- Linux’ta Android ses girişinin yerine kaydedilmiş Türkçe ses örneği verilerek uygulamanın kayıt döngüsü ve Whisper JNI sınandı. Dur sonrası Whisper “Türkiye'nin başkenti Ankara'dır.” metnini döndürdü. İptal sıfır ses örneği döndürdü. Sessizliğe göre bitirme açıkken otomatik durdu, kapalıyken üç saniye sessizlikten sonra Dur’a kadar kayıtta kaldı.
- [Android 11 emülatör testi](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/actions/runs/49332553044) internet kapalıyken Beta 13 üzerinden güncellemeyi, sohbeti ve ses ayarını korumayı, otomatik okumayı ve temiz kurulumu doğruladı. Konuş ekranında İptal solda ve Dur sağda bulundu. İptal ile ana ekrana geri dönüldü.
- Cloudflare indirme sayfasındaki düğmeyle mobil Chromium görünümünden indirilen APK’nın adı, boyutu ve özeti eşleşti. Beta 13 dosya bağlantısı da kontrol edildi.
- Fiziksel Xiaomi 11T’de mikrofonla konuşma denenmedi. Dur anındaki canlı metin son söylenen kelimeyi henüz içermeyebilir.

## 0.19.1-beta.13

- Android 9+ ARM64 için tek dosya 3.973.044.132 bayt, sürüm kodu 191. SHA-256 `543fa87901bdd4ee4fa40e7f44f92408738dce0322fdae2458870eb2f9ab31f0`. APK v2 imzası ve Beta 11 ile aynı sertifika doğrulandı. İnternet izni yok. GGUF üstbilgisi, model ve ses dosyalarının özetleri kontrol edildi.
- 13 JVM ve 20 Robolectric testi geçti. Kapsamda yanıt ve bağlam ayarları, metin bölme, not şifreleme ve silme, DOCX/XLSX verileri, PDF sayfa seçimi ve iki farklı iki sayfalık PDF’nin metninde Ankara ve İzmir sıralaması var.
- Linux JNI testlerinde normal Gemma 3 4B IT metni akışla üretti ve iki görselde kırmızı ve maviyi sırayla buldu. Ege sesi yedek sese geçmeden ses üretti. Üç tur önceki ad, kişisel tercih ve belgedeki şehir denemesinde üç bilgi de yanıtta vardı. Model ayrıca dayanağı olmayan bir ayrıntı ekledi.
- Beta 12 geliştirme paketinde yalnızca görsellerden okunan örnek PDF’de şehir adları bir denemede kayboldu. Beta 13’te gömülü metin önceliklidir. Metin çıkarma testine ek olarak Linux üzerinde belgenin metniyle yapılan model denemesinde “Ankara ve İzmir” yanıtı alındı. Tarama ve görsellerde doğruluk garantisi yok.
- [Android 11 çevrimdışı kurulum testi](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/actions/runs/49172195704) Beta 11’den güncellemeyi, geçmiş ve ayarların korunmasını, otomatik okumayı ve temiz kurulumu doğruladı. Emülatör sesli okuma için yerel “Yardım” yanıtını kullanır. Gerçek model çıkarımı ayrı Linux testlerinde denendi.
- Cloudflare sayfasından mobil Chromium görünümünde başlatılan indirmenin adı, boyutu ve özeti imzalı APK ile eşleşti. Eski Beta 11 bağlantısı da denetlendi.
- Fiziksel Xiaomi 11T, ısınma, 16K kapasitenin tamamı, gerçek mikrofon ve kamera ile Android’de uçtan uca çok sayfalı belge okuma denenmedi.

## 0.18.0-beta.11

- Tek APK 3.969.932.022 bayt, sürüm kodu 180, Android 9+ ARM64. SHA-256 `e62db94a645f950f6b012d7440260111c7d3e358f002e3d1af5c8b8fd6c545a4`. Beta 10 ile aynı imza sertifikası, APK v2 imzası, 16 KB hizalama, ZIP ve tüm model özetleri doğrulandı. İnternet izni yok.
- Metin ve görsel bileşenlerinde GGUF üstbilgisi `Gemma-3-4B-It` olarak denetlendi. Paket içinde önceki MedGemma ağırlıkları bulunmuyor. Dosya boyutları ve özetleri [sabitlenmiş sürüm](https://huggingface.co/unsloth/gemma-3-4b-it-GGUF/tree/5a3566e716d80f709ed7b79817eaf7733d2a1fce) ile eşleşti.
- 19 JVM ve 17 Robolectric testi geçti. Eski modele ait iki dosyanın kaldırılması, diğer modellerin ve sohbet dosyasının korunması, varsayılan model, görsel kodlayıcı, ayarlar ve seslendirme denetlendi.
- Linux üzerinde aynı Kotlin ve masaüstü JNI ile Gemma 3 → Huihui → Gemma 3 geçişleri denendi. Basit başkent sorusunda Ankara, düz kırmızı görselde kırmızı yanıtları alındı. Gemma 3 yanıtı Ege ile 50.162 ses örneğine dönüştürüldü. Bu deneme tıbbi doğruluğu ölçmez. Xiaomi 11T üzerinde hız, mikrofon ve hoparlör test edilmedi.
- [Android 11 emülatörü](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/actions/runs/49164605979) ağ kapalıyken Beta 10 üzerinden güncellemeyi ve sıfırdan kurulumu geçti. Gemma 3 4B’nin seçilmesi, yeniden açılış, eski sohbet, ek menüsü ve sesli okuma tercihi doğrulandı. Otomatik oynatma denemesinde yerleşik ilaç uyarısı kullanıldı. Gerçek model yanıtları Linux’ta test edildi.
- Herkese açık Cloudflare sayfasındaki düğmeden mobil Chromium görünümünde tek APK indirildi. Dosya adı, boyut ve SHA-256 özeti imzalı paketle eşleşti. Üç ses örneği oynatıldı.

## 0.17.0-beta.10

- Tek APK 3.969.936.090 bayt, sürüm kodu 170, Android 9+ ARM64. SHA-256 `7ae493699646eb0a61a44d2b90a12b5db776aa7d198ad2a47cf9e93c98385888`. Beta 9 ile aynı imza sertifikası, APK v2 imzası, 16 KB hizalama, ZIP ve model özetleri doğrulandı. İnternet izni yok.
- 18 JVM ve 17 Robolectric testi geçti. Varsayılan MedGemma, eski kurulumdan kalan modeller, görsel kodlayıcı seçimi, görünür denetimler, Düşünme tercihinin korunması ve otomatik seslendirme kontrol edildi.
- Linux üzerinde paketle aynı Kotlin kodu ve masaüstü için derlenen JNI ile MedGemma → Huihui → MedGemma geçişleri denendi. Başkent sorusunda üç yanıt da Ankara’yı belirtti. MedGemma tek renkli örnek görseli kırmızı olarak tanıdı. Bu basit deneme tıbbi doğruluğu ölçmez.
- Linux üzerinde eşzamanlı görüntü işleme sırasında yedek Türkçe ses kullanıldı. Tek başına çalıştırıldığında Ege ile 50.162 ses örneği üretildi. Bu test fiziksel Xiaomi 11T’de mikrofon, hoparlör veya hız ölçümü değildir.
- [Android 11 emülatöründe](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/actions/runs/49161286310) internet kapalıyken Beta 9’dan yükseltme ve temiz kurulum geçti. Önceki sohbet ve tercihler, Huihui’ye geçiş, Düşünme anahtarı, ek menüsü, yeniden açılışta MedGemma seçimi kontrol edildi. Otomatik oynatma için yerleşik ilaç uyarısı kullanıldı. Tam model üretimi Linux üzerinde test edildi.
- Mobil Chromium görünümünde Cloudflare sayfasından tek APK indirildi. Dosya adı, boyut ve SHA-256 özeti imzalanan paketle eşleşti. Üç ses örneği oynatıldı.

## 0.16.1-beta.9

- Android 9+ ARM64, sürüm kodu 161. Tek APK 3.637.869.122 bayt. SHA-256 `e353757e7811548f0ba298db7a3f11cd4ffcc6b0e234dc1478c4ffca59184219`. Beta 8 ile aynı sertifika, APK v2 imzası, 16 KB hizalama, ZIP ve tüm model özetleri doğrulandı. Uygulamada internet izni yok.
- 18 JVM ve 16 Robolectric testi geçti. Eski hızlı yanıt ayarının taşınması, model seçiminin saklanması, görsel sorulardan sonra seçilen modele dönüş ve [ayar ekranı](docs/screens/models.png) kontrol edildi.
- Linux üzerinde uygulamanın Kotlin kodu ve masaüstü JNI ile Huihui, ardından kırmızı bir görsel için Qwen3.5 2B ve tekrar Huihui kullanıldı. İlk denemede Düşünme açıkken Huihui yerel kısa yanıt talimatını tekrarladı. Bu metnin ekrana veya sese gelmesini önleyen ve aynı modelle bir kez yeniden deneyen düzeltme eklendi. Son denemede başkent sorusuna Düşünme kapalı ve açıkken Ankara yanıtı alındı. Ayrı bir denemede üç modelin de yanıtı Ege ile ses verisine çevrildi.
- [Android 11 emülatör testi](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/actions/runs/49107485260) geçti. Ağ kapalıyken 0.15.1 sürümünden kaldırmadan güncelleme, ek menüsü, Huihui seçiminin yeniden açılışta korunması, önceki sohbet, Düşünme ve Sesli oku kontrol edildi. Otomatik oynatma için yerleşik ilaç uyarısı kullanıldı. Fiziksel Xiaomi 11T üzerinde hız, mikrofon veya hoparlör denenmedi. Bu testler tıbbi doğruluğu ölçmez.
- Mobil Chromium görünümünde herkese açık indirme düğmesiyle tek APK indirildi. Dosya adı, bayt sayısı ve SHA-256 özeti imzalı paketle eşleşti. Üç ses örneği oynatıldı.

## 0.15.1-beta.8

- Sürüm kodu 151. Boyut 3.110.365.602 bayt. SHA-256 `59c0b07c72916eca8545d5d310bf3d9f54fcaf83e33cc97158592e144ae2b516`. APK v2 imzası, hizalama, arşiv, model özetleri ve izinler doğrulandı. Aynı imzalama sertifikası kullanıldı.
- Önceki 150 numaralı pakette Android 11 emülatör testi güncellemeyi, sohbetleri ve ayarları doğruladı. Otomatik ses hazırlığı başladı ancak 180 saniye içinde oynatma görülmedi. Bu nedenle 151 numaralı pakette sinir ağı sesi bir parça için dört saniyeyi aşarsa yerel eSpeak NG sesi kullanılır. Bu eşik tüm sorunun yanıtlanma süresi için geçerli değildir.
- 15 JVM ve 16 Robolectric testi geçti. Takılan ses üretiminde tekrar iş birikmemesi, geciken sesin atılması ve sonraki isteğin normal çalışması denetlendi. Linux üzerinde ses motoru bilerek geciktirildiğinde 4,08 saniyede yedek ses verisi elde edildi. İlk yük denemesinde Java kapanışında yerel iş parçacığı çökmesi görüldü. Son pakette iş parçacığı işlemi tamamlayıp boşta kaldığında kapanıyor. Aynı deneme sorunsuz tamamlandı.
- Ayrı bir Linux denemesinde Ege, Serdar, Ayşe ve DFKI sesleri kısa bir selamlamayı yedeğe geçmeden sentezledi. Test bilgisayarı Android telefon hızını temsil etmez. Fiziksel Xiaomi 11T denenmedi. [151 numaralı APK için Android 11 testi](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/actions/runs/49105180063).
- Herkese açık indirme düğmesinden mobil Chromium görünümünde indirilen APK’nın adı, uzunluğu ve SHA-256 özeti yerel paketle eşleşti. Önceki sürümlerin dosya bağlantıları korundu.

## 0.15.0-beta.8

- Android 9+ ARM64, sürüm kodu 150. Tek paket 3.110.349.218 bayt. SHA-256 `1f81fe79cba12235fff061cef8b38b8788bdeea9c961d4dc8ab7b11839cc5943`. Beta 7 ile aynı imza sertifikası, APK v2 imzası, 16 KB hizalama, ZIP ve bileşen özetleri doğrulandı. İnternet izni yok.
- 14 JVM ve 16 Robolectric testi geçti. Geçici ses meşguliyetinden sonra otomatik oynatma, deneme sırasında iptal, medya sesinin sıfır olması, otomatik okumanın kapalı olması, hızlı model tercihinin korunması ve cümle sınırı denetlendi. Bu testler ses çıkışını taklit eder.
- Linux x86_64 üzerinde paketle aynı Kotlin kodu ve masaüstü için derlenmiş JNI ile iki iş parçacığında dört kısa soru denendi. Düşünme kapalıydı. İlk metin parçasına kadar geçen sürenin ortancası hızlı modelde 3,34 sn, 2B modelde 6,92 sn oldu. Tamamlanan yanıtlarda ortancalar sırasıyla 4,72 ve 9,35 sn oldu. Model yükleme, mikrofon ve seslendirme süreleri hariçtir. Deneme sırasında bilgisayarda başka işler de yürüyordu. Bu ölçüm Xiaomi 11T hızını göstermez.
- Deneme soruları başkent, uyku, selamlama ve toplama hakkındaydı. Küçük model uykunun işlevini hatalı açıkladı. Büyük model basit toplamayı yanlış yanıtladı. İki modelde de doğru çıkan başkent yanıtı Ege ile ayrı ayrı sentezlendi. Her kayıtta sıfırdan farklı 22.050 Hz ses sinyali elde edildi. Bu bir klinik doğrulama değildir.
- [Beta 7 üzerinden Android 11 güncelleme ve sesli okuma denemesi](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/actions/runs/49102909068) için güncel sonuç bağlantıdadır. Fiziksel Xiaomi 11T hoparlörü ve mikrofonu test edilmedi.
- Mobil Chromium görünümünde indirme sayfasındaki düğmeyle tek APK indirildi. Dosya adı, boyut ve SHA-256 özeti yerel imzalı paketle eşleşti. Üç ses örneği oynatıldı.

## 0.14.0-beta.7

- Android 9+ ARM64, sürüm kodu 140. Paket 2.577.832.846 bayt. SHA-256 `0673b2f4506d1c456434db554b460b402ab66daea847083d6dc8f7da282e41ea`. APK v2 imzası Beta 6 ile aynı sertifikayı taşıyor. ZIP bütünlüğü, 16 KB hizalama, kitaplıklar ve model özetleri doğrulandı. İnternet, kamera veya genel depolama izni eklenmedi. Çekim Android kamera uygulamasına bırakılır.
- 13 JVM ve 12 Robolectric testi geçti. + menüsü, seçim iptali, yazılı taslak, Android FileProvider ile örnek JPEG alma, küçültme, RGB dönüşümü, geçici fotoğrafı silme, eki kaldırma, TXT gönderirken güvenlik yanıtı ve uzun metin hatası sınandı. PDF gezinme testi iki örnek önizleme kullandı. Android PDF motoru bu JVM ortamında yok.
- Linux x86_64 üzerinde gerçek JNI, Qwen3.5 2B Q4_K_M ve F16 görsel kodlayıcıyla yapılan denemelerde kırmızı ve mavi görseller tanındı. 768 × 640 görselde ANKARA sözcüğü ve örnek metindeki Pazartesi günü doğru okundu. Bu sonuçlar küçük yazı, tıbbi belge okuma, tanı doğruluğu veya Xiaomi 11T hızı için ölçüm değildir.
- [İlk Android 11 denemesi](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/actions/runs/49098807764) Beta 6 üzerindeki anahtarın etiketi ve durumu ayrı düğümlerde bulunduğundan güncelleme öncesinde durdu. [Düzeltilen testin sonucu](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/actions/runs/49099300300) aynı imzalı APK içindir. Xiaomi 11T’de kamera, galeri, gerçek PDF ve mikrofon denenmedi.
- Mobil Chromium görünümünde indirme sayfasındaki bağlantıdan dosyanın tamamı indirildi. Boyutu ve SHA-256 özeti imzalı APK ile eşleşti. Sayfadaki üç ses örneği oynatıldı. Önceki sürümün doğrudan indirme bağlantısı korundu.

## 0.13.1-beta.6

- Sürüm kodu 131. ARM64 APK 1.909.213.638 bayt. SHA-256 özeti `5df3daf3c7031eb838f62357ebd8e12b44101fbcbb5dd1a806157ce68f8deaff`. APK v2 imzası Beta 5 ile aynı sertifikada. ZIP, hizalama, Qwen3.5-2B Q4_K_M, Whisper, Vosk, Seslen ve DFKI özetleri kontrol edildi. APK internet izni istemiyor.
- 13 JVM ve 9 Robolectric testi geçti. Düşünme ilk açılışta kapalı. Dokunarak açma ve kapatma, sesli okuma tercihinin bağımsızlığı, taslağın korunması, yeni oturumda seçimin okunması ve iptal sınandı. 360 × 800 dp ekran görüntüleri örnek verilerle alındı.
- Linux üzerinde gerçek GGUF ve JNI ile Türkçe sorular denendi. Deneme sürümünde düşünme sınırında erken kesilen bir üretimde İngilizce yönergeler görüldü. Bu paket yayımlanmadı. Sürüm 131’de ek işlem 128 token ile sınırlı. Düşünme bitmediyse asistan turu kapatılıp aynı model bağlamında ayrı bir yanıt turu açılır. Ara tokenlar ekrana, ses motoruna veya geçmişe gönderilmez. Düşünme açıkken uyku, başkent, toplama ve selamlama testlerinde Türkçe yanıt alındı. Selamlama yanıtı doğal değildi. Hız ve tıbbi doğruluk garantisi yoktur.
- İndirme sunucusu belirli sürümlere sabitlenmiş dosyaları APK imza düzenine göre akışta birleştirir. Android tarafında ek indirme yapılmaz. İki dağıtım adresinde de ilk baytlar, ana adreste son sekiz bayt ve APK başlıkları denetlendi.
- Mobil Chrome görünümünde Chromium ile ana sayfadan APK’nın tamamı indirildi. Dosya adı, boyutu ve SHA-256 özeti yerel imzalı paketle eşleşti. Sayfadaki üç ses örneği oynatıldı.
- [Android 11 güncelleme testi](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/actions/runs/49092860834) ve [GitHub Release dosyası](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/actions/runs/49092867103) için güncel durum bağlantılardadır. Fiziksel Xiaomi 11T testi yapılmadı.

## 0.12.0-beta.5

İmzalı ARM64 APK 3.118.267.466 bayt, sürüm kodu 120. SHA-256 özeti `a00633c645de2bd58259239bc79f74af3ee6561695f99f9d97874b7b471db704`. Beta 4 ile aynı RSA sertifikası kullanıldı. APK v2 imzası, 16 KB hizalama, paket izinleri, yerel kütüphaneler, ZIP bütünlüğü ve model özetleri denetlendi. İnternet izni yok. [GitHub üzerinde yeniden oluşturma ve doğrulama](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/actions/runs/49051399074).

- 13 JVM ve 8 Robolectric testi geçti. Kısmi yanıt, iptal, ses düğmelerinin durumu, şifreli geçmişin yeniden açılması, bozuk kayıtların atlanması, silme, geçmişten sohbeti açma ve ses tercihi denendi. Ekran görüntüleri örnek verilerle 360 × 800 dp düzende alındı. JVM şifreleme testinde geçici AES anahtarı kullanıldı.
- Linux üzerinde gerçek MedGemma 1.5 4B IT Q4_K_M ve JNI kitaplığıyla “Uyku neden önemlidir?” sorusuna son yanıt öncesinde 18 farklı metin güncellemesi alındı. Başka bir üretim ilk geri çağrıda iptal edildi. Sonuç boş döndü.
- Seslen Ege ile “Türkiye'nin başkenti neresidir?” sorusu sentezlendi. Whisper Base bunu doğru çözdü. MedGemma sözcükleri sırayla üretti. Son yanıt “Türkiye'nin başkenti Ankara'dır.” oldu. Ege, Serdar, Ayşe ve DFKI bu metinden ayrı ayrı ses üretti. Yedek sese geçilmedi.
- Üç Seslen örneğinin ortak cümlesini Whisper Türkçe olarak noktalama farkıyla çözdü. Daha uzun denemelerde “önemlidir” sözcüğünün son ünlüsü ve 112’nin eki farklı çözüldü. Ses tanıma denemesi doğallık puanı vermez. Sesler yapaydır, Türkçe vurgu ve okunuşlar her zaman doğru olmayabilir.

[Android 11 üzerinde çevrimdışı güncelleme](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/actions/runs/49051835805) geçti. İlk denemede 12 GB veri bölümünde 6,3 GB boş yer olmasına rağmen Android güncellemeyi alan yetersizliğinden reddetti. 24 GB veri bölümüyle Wi-Fi ve mobil veri kapalıyken Beta 4 kuruldu, hazırlandı ve üzerine Beta 5 yüklendi. Yazılı soruya hazır ilaç uyarısı gösterildi. Düzeltme, zorla kapatma, yeniden açıp Geçmiş’ten aynı soru ve yanıtı okuma, Ege sesi denemesi ve yeniden başlatma doğrulandı. ARM64 kodunu x86 üzerinde çeviren emülatörde ses denemesi yaklaşık 4 dakika sürdü. Emülatör ses çıkışı kapalıydı. Fiziksel Xiaomi 11T mikrofonu, hoparlörü, bellek kullanımı ve gecikme ölçülmedi.

Mobil Chrome görünümünde Chromium ile yayın sayfasındaki üç yapay ses örneği oynatıldı. APK düğmesinden 3.118.267.466 baytlık tek dosya indirildi. SHA-256 özeti imzalı APK ile eşleşti. İki indirme alan adı, parça sınırındaki sekiz bayt ve önceki iki sürümün bağlantıları doğrulandı.

## 0.11.0-beta.4

- İmzalı ARM64 paketi 2.792.647.174 bayt. SHA-256 özeti `a2402b1c4c53019939d83b558e575c9ce51cb3bd95c76df5fd05a73e3d531f31`. Önceki APK ile aynı sertifika, sürüm kodu 110. İmza, 16 KB hizalama, model özetleri, yerel kütüphaneler ve izinler denetlendi. Uygulamada internet izni yok.
- 11 JVM testi ve 6 Robolectric ekran testi geçti. Mikrofon izni olmadan yazılı soru gönderme, yerel ilaç uyarısını görme, ses tercihini saklama, boş ve fazla uzun girişi düzeltme, geçici metin, düzeltme ve oturum temizleme sınandı. Ekran görüntülerindeki konuşma metni ve ses seviyesi test verisidir.
- Linux üzerinde canlı taslak kodu ve aynı Türkçe model, Vosk 0.3.45 masaüstü kitaplığı ve 16 kHz Türkçe yapay ses kaydıyla denendi. On farklı geçici metin üretildi ve sözcük hataları görüldü. Android paketindeki Vosk 0.3.75 ayrıca cihaz mikrofonuyla sınanmalıdır. Sadece son Whisper çözümü veya kullanıcının gönderdiği yazı soru olarak işlenir.

[Android 11 güncelleme testi](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/actions/runs/49036211692) geçti. ARM64 çevirili emülatörde Wi-Fi ve mobil veri kapatıldı. Beta 3 kurulup hazırlandı. Üzerine Beta 4 yüklendi ve uygulama doğrudan konuşma ekranıyla açıldı. Klavyeyle “Kac mg” yazılıp gönderildi. Yerel ilaç güvenliği yanıtı gösterildi. Sesli okuma, Düzelt ile metnin giriş alanına dönmesi, DFKI ses denemesi ve yeniden açılış kontrol edildi. Bu soru MedGemma üretimini tetiklemez. Fiziksel telefonda mikrofon, gecikme ve genel soruya model yanıtı ayrıca sınanmalıdır.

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
