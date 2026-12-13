# Sağlık Dostum bileşenleri

Bu projenin uygulama kodu [GPL-3.0](LICENSE) ile sunuluyor. Diğer bileşenlerin kendi koşulları geçerlidir. Lisanslar [assets/licenses](app/src/main/assets/licenses) altında ve APK içindedir. Sürüm ve kaynak dosyası özetleri scripts dizinindedir. Qwen ve Huihui yalnızca önceki kurulumdan korunur.

| Bileşen | Kaynak ve sağlayıcı | Kullanım ve koşul |
|---|---|---|
| PdfBox-Android 2.0.27.0 | [Tom Roush ve Apache PDFBox](https://github.com/TomRoush/PdfBox-Android) | [Apache 2.0](app/src/main/assets/licenses/qwen35.txt), şifresiz PDF metni |
| Huihui-Qwen3.5-0.8B-abliterated | [huihui-ai](https://huggingface.co/huihui-ai/Huihui-Qwen3.5-0.8B-abliterated), [mradermacher GGUF](https://huggingface.co/mradermacher/Huihui-Qwen3.5-0.8B-abliterated-GGUF) | Q4_K_M, [Apache 2.0](app/src/main/assets/licenses/qwen35.txt) |
| Qwen3.5 0,8B | [Qwen Team](https://huggingface.co/Qwen/Qwen3.5-0.8B), [Unsloth GGUF](https://huggingface.co/unsloth/Qwen3.5-0.8B-GGUF) | Q4_K_M, [Apache 2.0](app/src/main/assets/licenses/qwen35.txt) |
| Qwen3.5 2B | [Qwen Team](https://huggingface.co/Qwen/Qwen3.5-2B), [Unsloth GGUF](https://huggingface.co/unsloth/Qwen3.5-2B-GGUF) | Q4_K_M ve mmproj-F16, [Apache 2.0](app/src/main/assets/licenses/qwen35.txt) |
| Gemma 3 4B IT | [Google](https://huggingface.co/google/gemma-3-4b-it), [Unsloth GGUF](https://huggingface.co/unsloth/gemma-3-4b-it-GGUF) | Q4_K_M ve F16 görsel kodlayıcı, Beta 11. [Gemma](https://gemma.ai/resources/terms) |
| llama.cpp | [ggml](https://github.com/ggml-org/llama.cpp) | MIT, metin üretimi ve mtmd görsel işleme |
| Vosk 0.3.75 ve vosk-model-small-tr-0.3 | [Alpha Cephei](https://alphacephei.com/vosk/models), [Vosk API](https://github.com/alphacep/vosk-api) | Apache-2.0, çevrimdışı canlı konuşma taslağı |
| Whisper Base | [OpenAI](https://github.com/openai/whisper), [GGML](https://huggingface.co/ggerganov/whisper.cpp) | MIT, Türkçe konuşma tanıma |
| whisper.cpp | [ggml](https://github.com/ggml-org/whisper.cpp) | MIT, Android JNI |
| eSpeak NG | [Duddington, Dunn ve katkıcılar](https://github.com/espeak-ng/espeak-ng/tree/212928b394a96e8fd2096616bfd54e17845c48f6) | GPL-3.0+, hazır tr+m3 sesi. Tam kaynak ve üretim adımları scripts/voice.sh içinde |
| ONNX Runtime 1.22.0 | [Microsoft](https://github.com/microsoft/onnxruntime) | MIT ve üçüncü taraf bildirimleri |
| DFKI OT | [DFKI GmbH](https://github.com/marytts/dfki-ot-data), [Piper](https://huggingface.co/rhasspy/piper-voices) | Tam APK içinde değişiklik yapılmadan kullanılan Türkçe DFKI sesi. Kayıtlar CC BY-NC-SA 4.0. [Ses kartı](app/src/main/assets/licenses/dfki.txt) |
| Noto Sans | [Google](https://github.com/notofonts) | OFL 1.1, özgün Regular ve Bold |
| Tasarım | [Kaan Savukduran, Terminal Kadıköy](https://github.com/kaansavukduran/terminalkadikoy) | Koyu zemin ve turuncu vurgu referansı. Simgeler bu proje için vektörle çizildi |
| AndroidX, Kotlin ve Gradle | [Android](https://developer.android.com/jetpack), [JetBrains](https://kotlinlang.org), [Gradle](https://gradle.org) | Apache-2.0 |
| Seslen TTS ve örnek yapay sesler | [seslen-tr](https://huggingface.co/seslen-tr/seslen-tts/tree/1fcd8654817378f99ebcb79ca79e6187ea06404f) | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/), özgün ONNX modelleri, yeniden biçimlendirilmiş semboller ve üç nötr stil. [Koşullar](app/src/main/assets/licenses/seslen.txt). docs/audio altındaki MP3 dosyaları uygulamanın Kotlin sentezleyicisinin ürettiği yapay seslerdir. |
