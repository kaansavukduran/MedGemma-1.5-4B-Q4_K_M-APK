#include <jni.h>
#include "whisper.h"
#include <atomic>
#include <memory>
#include <mutex>
#include <string>
#include <vector>

// A cancelled task remains cancelled even when the next recording starts.
namespace {
std::atomic<jlong> epoch{0};
std::mutex decodeMutex;

bool cancelled(void *id) {
    return epoch.load(std::memory_order_acquire) != *static_cast<jlong *>(id);
}
void discardLogs(ggml_log_level, const char *, void *) {}

jbyteArray fail(JNIEnv *env, const char *message) {
    if (!env->ExceptionCheck()) {
        jclass type = env->FindClass("java/lang/IllegalStateException");
        if (type) env->ThrowNew(type, message);
    }
    return nullptr;
}
}

extern "C" JNIEXPORT void JNICALL
Java_tr_saglikdostum_Hearing_nativeInvalidate(JNIEnv *, jobject, jlong next) {
    epoch.store(next, std::memory_order_release);
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_tr_saglikdostum_Hearing_nativeDecode(JNIEnv *env, jobject, jstring model,
                                         jfloatArray samples, jlong id) {
    try {
        std::lock_guard<std::mutex> lock(decodeMutex);
        if (cancelled(&id)) return nullptr;
        const auto n = env->GetArrayLength(samples);
        if (n == 0) return nullptr;
        if (n > 106 * WHISPER_SAMPLE_RATE) return fail(env, "Recording too long");
        std::vector<float> audio(n);
        env->GetFloatArrayRegion(samples, 0, n, audio.data());
        if (env->ExceptionCheck()) return nullptr;

        whisper_log_set(discardLogs, nullptr);
        auto options = whisper_context_default_params();
        options.use_gpu = false;
        const char *path = env->GetStringUTFChars(model, nullptr);
        if (!path) return nullptr;
        whisper_context *raw;
        try {
            raw = whisper_init_from_file_with_params(path, options);
        } catch (...) {
            env->ReleaseStringUTFChars(model, path);
            throw;
        }
        env->ReleaseStringUTFChars(model, path);
        std::unique_ptr<whisper_context, decltype(&whisper_free)> ctx(raw, whisper_free);
        if (cancelled(&id)) return nullptr;
        if (!ctx || !whisper_is_multilingual(ctx.get())) return fail(env, "Cannot load multilingual Whisper model");

        auto params = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
        params.language = "tr";
        params.detect_language = false;
        params.translate = false;
        params.no_context = true;
        params.n_threads = 4;
        params.print_progress = false;
        params.print_special = false;
        params.print_realtime = false;
        params.print_timestamps = false;
        params.suppress_nst = true;
        params.greedy.best_of = 1;
        params.temperature_inc = 0.0f;
        params.abort_callback = cancelled;
        params.abort_callback_user_data = &id;
        const int status = whisper_full(ctx.get(), params, audio.data(), n);
        if (cancelled(&id)) return nullptr;
        if (status != 0) return fail(env, "Whisper decoding failed");
        std::string text;
        const int count = whisper_full_n_segments(ctx.get());
        for (int i = 0; i < count; ++i) {
            // Discard the whole request instead of silently omitting an uncertain segment.
            if (whisper_full_get_segment_no_speech_prob(ctx.get(), i) > 0.60f) return nullptr;
            const char *segment = whisper_full_get_segment_text(ctx.get(), i);
            if (segment) text += segment;
        }
        if (cancelled(&id) || text.empty()) return nullptr;
        // Kotlin decodes standard UTF-8. NewStringUTF expects modified UTF-8.
        auto bytes = env->NewByteArray(static_cast<jsize>(text.size()));
        if (bytes) env->SetByteArrayRegion(bytes, 0, static_cast<jsize>(text.size()),
                                          reinterpret_cast<const jbyte *>(text.data()));
        return bytes;
    } catch (...) {
        return fail(env, "Whisper initialization or decoding failed");
    }
}
