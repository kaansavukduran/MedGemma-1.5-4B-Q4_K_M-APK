# Sağlık Dostum

## [⬇ Sağlık Dostum APK’yı indir · 2,75 GB](https://saglik-dostum-apk.pages.dev/)

**Android · 0.10.0 Beta 3**

Sayfada **APK’yı indir** düğmesine dokunun. Tek dosyada MedGemma, Türkçe konuşma tanıma ve erkek sesi bulunur. GitHub hesabı gerekmez.

İndirme başlamazsa Chrome’un adres çubuğuna `https://saglik-dostum-apk.pages.dev/indir` yazın. [Alternatif indirme sayfası](https://saglik-dostum-indir.kaan-savukduran.workers.dev/)

Xiaomi 11T için çevrimdışı, sesli Android yardımcısı. Tek dokunuşla Türkçe soru sorulur. Yanıt otomatik olarak erkek sesiyle okunur. Günlük ekranda yalnız ses kontrolleri bulunur.

**Deneysel beta.** Genel sağlık bilgileri hatalı olabilir. Konuşma tanıma sistemi bir sözcüğü veya olumsuzluğu yanlış duyabilir. Tıbbi karar, tanı, ilaç ve tedavi için bir sağlık uzmanına başvurun. Acil durumlarda **112'yi kendiniz arayın**. Uygulama acil çağrı başlatamaz, belirtilerin tümünü tanıyamaz ve güvenli yanıt garantisi vermez. [Google'ın kullanım sınırları](https://developers.google.com/health-ai-developer-foundations/medgemma/model-card).

## Uygulama ekranları

Android arayüz testinden görüntüler. Sırasıyla ilk kurulum, konuşma ve yanıtı tekrar dinleme.

<img src="docs/screens/setup.png" width="30%" alt="İlk kurulum"> <img src="docs/screens/talk.png" width="30%" alt="Konuş düğmesi"> <img src="docs/screens/replay.png" width="30%" alt="Tekrar dinle">

## İlk kurulum

1. İndirmeden önce yaklaşık 9 GB boş alan ayırın. APK, Android'in kurduğu kopya ve hazırlanan veriler birlikte yaklaşık 8,2 GB yer kaplar.
2. **Saglik-Dostum-0.10.0-beta.3-arm64-v8a.apk** dosyasını indirin ve Android’de açıp **Yükle** veya **Güncelle** seçeneğine dokunun. Android kurulum izni isterse yalnızca kullandığınız dosya yöneticisine geçici izin verin. Güvenlik taramasını kapatmayın. Kurulum bitince geçici izni geri alın.
3. **Sağlık Dostum** uygulamasını açın. [Kullanım koşullarını](https://developers.google.com/health-ai-developer-foundations/terms) okuyun. Kabul ediyorsanız **Kabul et ve başla** seçeneğine dokunun. Hazırlık otomatik tamamlanır. Mikrofon için **Uygulamayı kullanırken** seçeneğine dokunun.
4. **Konuş** düğmesine bir defa dokunun, kısa sesten sonra “Uyku neden önemlidir?” diye sorun ve bekleyin. Yanıt otomatik okunur. **Durdur** ve **Tekrar dinle** ses kontrolleridir. Ayarlar için **Konuş** düğmesini basılı tutun.

APK başka bir cihazdan kabloyla aktarılabilir. İlk açılış dahil internet gerekmez. Model, konuşma tanıma ve erkek sesi tek pakettedir. Hazırlık bittikten sonra İndirilenler’deki APK kopyası kaldırılabilir. Uygulamanın kendisini kaldırmak özel verileri ve tercihleri siler.

## Paketin içeriği

Unsloth MedGemma 1.5 4B IT Q4_K_M, Whisper Base ve DFKI Türkçe erkek sesi ilk açılışta cihaz üzerinde SHA-256 ile denetlenir. Önceden içe aktarılmış ve doğrulanmış bileşenler korunur. DFKI çalışamazsa eSpeak NG tr+m3 yedek sestir. Bu paket kişisel ve ticari olmayan kullanım içindir. Model kullanımı HAI-DEF sözleşmesinin [3.2 bölümündeki kısıtlamalara](app/src/main/assets/licenses/hai-terms.txt) ve [yasak kullanım politikasına](app/src/main/assets/licenses/hai-policy.txt) tabidir.

## Gizlilik

Mikrofon kullanıcı dokunduktan sonra açılır. Ön planda son iki konuşma turu ve tekrar için son yanıt geçici bellekte kalır. Uygulama arka plana geçtiğinde oturum temizlenir. Modeller ve tercihler kalır. Kullanıcının sesini ve konuşma metnini kalıcı kayda veya ağ hizmetine gönderen bir işlev yoktur. Telefonun ses çıkışı, ve erişilebilirlik hizmetleri Android tarafından yönetilir.

## Derleme

Linux x86_64, JDK 21, Android SDK Platform 35, Build Tools 35.0.0, NDK 27.2.12479018, CMake 3.31, Ninja, Python 3, curl, sha256sum ve C++ derleyicisi gerekir. ANDROID_HOME SDK dizinini göstermelidir. Kaynaklar ve Whisper Base ilk derlemede sabit özetle indirilir.

```bash
bash scripts/llm.sh
bash scripts/asr.sh
bash scripts/voice.sh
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
