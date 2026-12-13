# Sağlık Dostum

## [⬇ Sağlık Dostum APK’yı indir · 3,12 GB](https://saglik-dostum-apk.pages.dev/)

**Android · 0.12.0 Beta 5**

Sayfada **APK’yı indir** düğmesine dokunun. Tek dosyada MedGemma, Türkçe konuşma tanıma ve Türkçe yapay sesler bulunur. GitHub hesabı gerekmez.

İndirme başlamazsa Chrome’un adres çubuğuna `https://saglik-dostum-apk.pages.dev/indir` yazın. [Alternatif indirme sayfası](https://saglik-dostum-indir.kaan-savukduran.workers.dev/)

Xiaomi 11T için çevrimdışı Türkçe sesli ve yazılı yardımcı. Önceki sürümü kaldırmadan yeni APK’yı açıp **Güncelle** seçeneğine dokunun.

- **Konuş** düğmesine dokunun. Konuşurken ses seviyesi ve geçici metin görünür. Kısa bir sessizlikten sonra uygulama sorunun tamamını tekrar çözümler. Taslak değişebilir.
- **Sorunuzu yazın** alanına dokunup yazın ve **Gönder** düğmesine basın. Mikrofon izni gerekmez.
- **Sorunuz** bölümünde yanlış duyulan metni **Düzelt** ile değiştirip tekrar gönderebilirsiniz.
- MedGemma yazarken tamamlanan kelimeler **Taslak** olarak görünür. Taslak değişebilir. Yanıtın tamamı kontrol edildikten sonra sesli okuma başlar. Hazır güvenlik uyarıları doğrudan gösterilir. **Durdur** sesi keser, metin kalır. **Tekrar dinle** son yanıtı okur. **Sesli oku** anahtarı otomatik seslendirme tercihinizi kaydeder.
- **Geçmiş** bölümünden bir sohbeti açın. Son soru ve yanıtı görürsünüz. Eski mesajları okumak için **Önceki mesajları göster** düğmesine dokunun. Aynı sohbetten devam edebilir veya **Geçmiş → Yeni sohbet** ile baştan başlayabilirsiniz.
- **Ayarlar → Türkçe yapay ses** bölümünde bir ses seçin, **Sesi dene** ve ardından **Konuşma ekranını aç** düğmesine dokunun. Varsayılan ses Ege’dir. Serdar, Ayşe ve önceki DFKI sesi de pakete dahildir.

Seslen yapay ses örnekleri · [Ege](docs/audio/ege.mp3) · [Serdar](docs/audio/serdar.mp3) · [Ayşe](docs/audio/ayse.mp3)

**Deneysel beta.** Genel sağlık bilgileri hatalı olabilir. Konuşma tanıma sistemi bir sözcüğü veya olumsuzluğu yanlış duyabilir. Tıbbi karar, tanı, ilaç ve tedavi için bir sağlık uzmanına başvurun. Acil durumlarda **112'yi kendiniz arayın**. Uygulama acil çağrı başlatamaz, belirtilerin tümünü tanıyamaz ve güvenli yanıt garantisi vermez. [Google'ın kullanım sınırları](https://developers.google.com/health-ai-developer-foundations/medgemma/model-card).

## Uygulama ekranları

Android arayüz testindeki örnek metinlerle ana ekran, canlı yanıt ve geçmiş görünümü.

<img src="docs/screens/talk.png" width="30%" alt="Konuşma ve yazı alanı"> <img src="docs/screens/stream.png" width="30%" alt="Canlı taslak"> <img src="docs/screens/history.png" width="30%" alt="Geçmiş">

## İlk kurulum

1. İndirmeden önce yaklaşık 11 GB boş alan ayırın. APK, Android'in kurduğu kopya ve hazırlanan veriler birlikte yaklaşık 9,3 GB yer kaplar.
2. **Saglik-Dostum-0.12.0-beta.5-arm64-v8a.apk** dosyasını indirin ve Android’de açıp **Yükle** veya **Güncelle** seçeneğine dokunun. Android kurulum izni isterse yalnızca kullandığınız dosya yöneticisine geçici izin verin. Güvenlik taramasını kapatmayın. Kurulum bitince geçici izni geri alın.
3. **Sağlık Dostum** uygulamasını açın. [Kullanım koşullarını](https://developers.google.com/health-ai-developer-foundations/terms) okuyun. Kabul ediyorsanız **Kabul et ve başla** seçeneğine dokunun. Hazırlık otomatik tamamlanır. İlk kez **Konuş** düğmesine dokunduğunuzda mikrofon için **Uygulamayı kullanırken** seçeneğini seçin.
4. **Konuş** düğmesine bir defa dokunun, kısa sesten sonra “Uyku neden önemlidir?” diye sorun ve bekleyin. Yanıt otomatik okunur. **Durdur** ve **Tekrar dinle** ses kontrolleridir. Ayarlar için sağ üstteki ayar simgesine dokunun.

APK başka bir cihazdan kabloyla aktarılabilir. İlk açılış dahil internet gerekmez. Model, konuşma tanıma ve Türkçe yapay sesler tek pakettedir. Hazırlık bittikten sonra İndirilenler’deki APK kopyası kaldırılabilir. Uygulamanın kendisini kaldırmak özel verileri ve tercihleri siler.

## Paketin içeriği

Canlı taslak için Vosk Türkçe küçük model paket içinde gelir. Taslak yapay zekâya gönderilmez. Soruyu Whisper Base yeniden çözümler. Unsloth MedGemma 1.5 4B IT Q4_K_M, Whisper Base, Seslen ve DFKI ses modelleri ilk açılışta cihaz üzerinde SHA-256 ile denetlenir. Önceden içe aktarılmış ve doğrulanmış bileşenler korunur. Seslen açılamazsa DFKI, DFKI çalışamazsa eSpeak NG tr+m3 yedek sestir. Bu paket kişisel ve ticari olmayan kullanım içindir. Model kullanımı HAI-DEF sözleşmesinin [3.2 bölümündeki kısıtlamalara](app/src/main/assets/licenses/hai-terms.txt) ve [yasak kullanım politikasına](app/src/main/assets/licenses/hai-policy.txt) tabidir.

## Gizlilik

Tamamlanan soru ve yanıtlar Beta 5’ten itibaren varsayılan olarak bu telefonda saklanır. Her mesaj çifti Android Keystore anahtarıyla AES-GCM kullanılarak şifrelenir. Uygulamaya erişebilen biri geçmişi açabilir. Yedekleme kapalıdır. Uygulama kaldırılırsa veya verileri temizlenirse geçmiş silinir. Eski sürümlerin kaydetmediği konuşmalar kurtarılamaz.

**Geçmiş → Sil** ile bir sohbeti, **Tüm geçmişi sil** ile tüm sohbetleri kaldırabilirsiniz. **Ayarlar → Ses ve diğer ayarlar → Sohbetleri telefonda kaydet** seçeneğini kapatıp kaydederseniz yeni mesajlar kaydedilmez. Mevcut kayıtlar kalır. Uygulama arka plana geçtiğinde ekrandaki oturum temizlenir. Model devam eden sohbetin en fazla iki önceki uygun soru ve yanıtından kısa parçalar kullanır.

Mikrofon yalnızca siz dokunduğunuzda açılır. Uygulama ses kaydı ve yarım taslakları diske yazmaz. İnternet izni yoktur. Android klavyesinin ve erişilebilirlik hizmetlerinin kendi gizlilik ayarları geçerlidir.

## Derleme

Linux x86_64, JDK 21, Android SDK Platform 35, Build Tools 35.0.0, NDK 27.2.12479018, CMake 3.31, Ninja, Python 3.11+, NumPy, curl, sha256sum ve C++ derleyicisi gerekir. ANDROID_HOME SDK dizinini göstermelidir. Kaynaklar ve Whisper Base ilk derlemede sabit özetle indirilir.

```bash
bash scripts/llm.sh
bash scripts/asr.sh
bash scripts/live.sh
bash scripts/voice.sh
export SESLEN_DIR="$PWD/build/seslen"
python3 scripts/seslen.py "$SESLEN_DIR"
./gradlew testDebugUnitTest assembleDebug
```

Gradle yalnızca uygulama tabanını üretir. Tam paket için Python 3.11+, SD_KEYSTORE mutlak anahtar yolu, SD_PASSWORD depolama ve anahtar parolası, saglikdostum anahtar takma adı kullanılır. Sırları Git dışında tutun. Aşağıdaki komutlar geliştirici içindir.

```bash
env -u SD_KEYSTORE -u SD_PASSWORD ./gradlew assembleRelease
curl -fL https://huggingface.co/unsloth/medgemma-1.5-4b-it-GGUF/resolve/3855f948626b7ae42bccd082757f15078c53e758/medgemma-1.5-4b-it-Q4_K_M.gguf -o medgemma.gguf
curl -fL https://huggingface.co/rhasspy/piper-voices/resolve/787e2bde51f316fdd6727dbe37b765f37c766413/tr/tr_TR/dfki/medium/tr_TR-dfki-medium.onnx -o dfki.onnx
bash scripts/bundle.sh app/build/outputs/apk/release/app-release-unsigned.apk medgemma.gguf dfki.onnx full.apk
bash scripts/check-apk.sh full.apk
```

[Kaynaklar ve lisanslar](CREDITS.md) · [Doğrulama](TESTS.md)
