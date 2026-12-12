# Sağlık Dostum

[**Android APK · 0.9.0 Beta 2 (193 MB)**](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/releases/download/v0.9.0-beta.2/Saglik-Dostum-0.9.0-beta.2-arm64-v8a.apk) · [**MedGemma modeli (2,49 GB)**](https://huggingface.co/unsloth/medgemma-1.5-4b-it-GGUF/resolve/3855f948626b7ae42bccd082757f15078c53e758/medgemma-1.5-4b-it-Q4_K_M.gguf?download=true)

Xiaomi 11T için çevrimdışı, sesli Android yardımcısı. Tek dokunuşla Türkçe soru sorulur. Yanıt otomatik olarak erkek sesiyle okunur. Günlük ekranda yalnız ses kontrolleri bulunur.

**Deneysel beta.** Genel sağlık bilgileri hatalı olabilir. Konuşma tanıma sistemi bir sözcüğü veya olumsuzluğu yanlış duyabilir. Tıbbi karar, tanı, ilaç ve tedavi için bir sağlık uzmanına başvurun. Acil durumlarda **112'yi kendiniz arayın**. Uygulama acil çağrı başlatamaz, belirtilerin tümünü tanıyamaz ve güvenli yanıt garantisi vermez. [Google'ın kullanım sınırları](https://developers.google.com/health-ai-developer-foundations/medgemma/model-card).

## Uygulama ekranları

Android arayüz testinden görüntüler. Sırasıyla ilk kurulum, konuşma ve yanıtı tekrar dinleme.

<img src="docs/screens/setup.png" width="30%" alt="İlk kurulum"> <img src="docs/screens/talk.png" width="30%" alt="Konuş düğmesi"> <img src="docs/screens/replay.png" width="30%" alt="Tekrar dinle">

## İlk kurulum

1. Telefonda indirmelerden önce yaklaşık 6 GB yer ayırın. [Sürümlerden](https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/releases) en yeni arm64 APK dosyasını indirin. Kaynak kod ZIP'ini açmanız gerekmez.
2. [MedGemma kullanım koşullarını](https://developers.google.com/health-ai-developer-foundations/terms) okuyun. [Unsloth MedGemma 1.5 4B IT Q4_K_M dosyasını indirin](https://huggingface.co/unsloth/medgemma-1.5-4b-it-GGUF/resolve/3855f948626b7ae42bccd082757f15078c53e758/medgemma-1.5-4b-it-Q4_K_M.gguf?download=true). Dosya 2.489.894.976 bayttır. PocketPal içindeki özel dizine erişim gerekmez. Başka boyutlar, başka dönüştürücüler ve görsel model dosyaları kabul edilmez.
3. Dosya Yöneticisi → İndirilenler → APK → Yükle. Android kurulum izni isterse yalnızca kullandığınız dosya yöneticisine geçici izin verin. Güvenlik taramasını kapatmayın. Kurulum bitince geçici izni geri alın.
4. Sağlık Dostum → **Model dosyasını seç** → İndirilenler → GGUF. Doğrulama bitene kadar bekleyin. Özel dizine kopyalandıktan sonra model her açılışta hazırdır. Orijinal dosyayı kaldırmadan önce uçak modunda çalıştığını kontrol edin.
5. **Mikrofona izin ver** → Uygulamayı kullanırken → **Erkek sesini dene**. Ses düzeyini telefonun yan düğmeleriyle ayarlayın.
6. **Konuşma ekranını aç**. Büyük **Konuş** düğmesine bir defa dokunun, “Uyku neden önemlidir?” diye sorun ve sessizce bekleyin. Yanıt okunduğunda **Durdur** veya ardından **Tekrar dinle** kullanılabilir. **Konuş** düğmesini basılı tutmak ayarları açar.

İlk indirmeleri başka bir cihazdan yapıp dosyaları kabloyla aktarabilirsiniz. Uygulama internet izni istemez. Güncellemede aynı imzalı yeni APK’yı mevcut sürümün üzerine kurun. Uygulamanın kaldırılması özel model kopyasını ve ayarları siler.

## İsteğe bağlı ikinci erkek sesi

Hazır Türkçe ses eSpeak NG tr+m3 ile gelir. [DFKI ses örneği](https://huggingface.co/rhasspy/piper-voices/resolve/787e2bde51f316fdd6727dbe37b765f37c766413/tr/tr_TR/dfki/medium/samples/speaker_0.mp3) daha doğal gelebilir. [Ses kartı](https://huggingface.co/rhasspy/piper-voices/blob/787e2bde51f316fdd6727dbe37b765f37c766413/tr/tr_TR/dfki/medium/MODEL_CARD) ile kullanım koşullarını inceleyin. Kişisel kullanım için [tr_TR-dfki-medium.onnx](https://huggingface.co/rhasspy/piper-voices/resolve/787e2bde51f316fdd6727dbe37b765f37c766413/tr/tr_TR/dfki/medium/tr_TR-dfki-medium.onnx?download=true) dosyasını indirip **Ses ve diğer ayarlar → DFKI ses dosyasını seç → Erkek sesini dene** adımlarını izleyin. JSON dosyası gerekmez. **Hazır sese dön** komutu bu sesin uygulama içindeki kopyasını kaldırır.

## Gizlilik

Mikrofon kullanıcı dokunduktan sonra açılır. Ön planda son iki konuşma turu ve tekrar için son yanıt geçici bellekte kalır. Uygulama arka plana geçtiğinde oturum temizlenir. Modeller ve tercihler kalır. Kullanıcının sesini ve konuşma metnini kalıcı kayda veya ağ hizmetine gönderen bir işlev yoktur. Telefonun ses çıkışı, erişilebilirlik hizmetleri ve dosya seçicisi Android tarafından yönetilir.

## Derleme

Linux x86_64, JDK 21, Android SDK Platform 35, Build Tools 35.0.0, NDK 27.2.12479018, CMake 3.31, Ninja, Python 3, curl, sha256sum ve C++ derleyicisi gerekir. ANDROID_HOME SDK dizinini göstermelidir. Kaynaklar ve Whisper Base ilk derlemede sabit özetle indirilir.

```bash
bash scripts/llm.sh
bash scripts/asr.sh
bash scripts/voice.sh
./gradlew testDebugUnitTest assembleDebug
```

Geliştirici APK'sı app/build/outputs/apk/debug/app-debug.apk konumuna yazılır. Yayın derlemesinde SD_KEYSTORE mutlak anahtar yolunu, SD_PASSWORD depolama ve anahtar parolasını belirtir. Anahtar takma adı saglikdostum. İmzalama sırlarını depoya eklemeyin.

```bash
./gradlew assembleRelease
bash scripts/check-apk.sh
```

[Kaynaklar ve lisanslar](CREDITS.md) · [Doğrulama](TESTS.md)
