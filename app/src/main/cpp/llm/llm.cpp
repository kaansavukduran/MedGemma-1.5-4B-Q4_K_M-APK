#include <jni.h>
#include <llama.h>
#include <algorithm>
#include <atomic>
#include <cstdint>
#include <memory>
#include <mutex>
#include <string>
#include <vector>
#if defined(__ANDROID__) && defined(__aarch64__)
#include <sys/auxv.h>
#include <asm/hwcap.h>
#endif

namespace {
using Model = std::unique_ptr<llama_model, decltype(&llama_model_free)>;
using Context = std::unique_ptr<llama_context, decltype(&llama_free)>;
using Sampler = std::unique_ptr<llama_sampler, decltype(&llama_sampler_free)>;

constexpr int kContextLimit = 1536;
constexpr int kBatch = 128;
std::mutex gate;
std::once_flag backend;
std::atomic<bool> stop{false};
Model model{nullptr, llama_model_free};
std::string loadedPath;

bool interrupted(void *) { return stop.load(std::memory_order_relaxed); }
bool keepLoading(float, void *) { return !interrupted(nullptr); }
void silence(ggml_log_level, const char *, void *) {}

std::string readBytes(JNIEnv *env, jbyteArray data, int limit) {
    if (!data) return {};
    const auto size = env->GetArrayLength(data);
    if (size <= 0 || size > limit) return {};
    std::string bytes(size, '\0');
    env->GetByteArrayRegion(data, 0, size, reinterpret_cast<jbyte *>(bytes.data()));
    if (env->ExceptionCheck() || bytes.find('\0') != std::string::npos) return {};
    return bytes;
}

// The wrapping application authenticates the GGUF by SHA-256 before calling load.
// Keep the mmap across requests, but no conversation history or KV cache between turns.
std::string infer(JNIEnv *env, jobject sink, const std::string &prompt, int maxTokens, int threads) {
    if (!model || prompt.empty() || maxTokens <= 0) return {};
    const auto *vocab = llama_model_get_vocab(model.get());
    const auto bos = llama_vocab_bos(vocab);
    if (bos == LLAMA_TOKEN_NULL) return {};

    // Gemma 3 IT folds instructions into the user turn. Only our delimiters
    // may tokenize into control tokens, never dictated text.
    std::vector<llama_token> input(kContextLimit);
    input[0] = bos;
    int used = 1;
    const auto append = [&](const std::string &text, bool parseSpecial) {
        int count = llama_tokenize(vocab, text.data(), static_cast<int>(text.size()),
                                   input.data() + used, kContextLimit - used, false, parseSpecial);
        if (count <= 0) return false;
        used += count;
        return true;
    };
    if (!append("<start_of_turn>user\n", true) || !append(prompt, false) ||
        !append("<end_of_turn>\n<start_of_turn>model\n", true)) return {};
    const int budget = std::min(maxTokens, 384);
    if (used + budget > kContextLimit || interrupted(nullptr)) return {};

    auto params = llama_context_default_params();
    params.n_ctx = ((used + budget + 255) / 256) * 256;
    params.n_batch = params.n_ubatch = kBatch;
    params.n_threads = params.n_threads_batch = std::clamp(threads, 1, 6);
    params.abort_callback = interrupted;
    params.no_perf = true;
    Context ctx{llama_init_from_model(model.get(), params), llama_free};
    if (!ctx) return {};
    for (int offset = 0; offset < used; offset += kBatch) {
        auto batch = llama_batch_get_one(input.data() + offset, std::min(used - offset, kBatch));
        if (interrupted(nullptr) || llama_decode(ctx.get(), batch) != 0) return {};
    }

    Sampler sampler{llama_sampler_init_greedy(), llama_sampler_free};
    if (!sampler) return {};
    std::vector<llama_token> generated;
    generated.reserve(budget);
    auto callback = sink ? env->GetMethodID(env->GetObjectClass(sink), "onBytes", "([B)V") : nullptr;
    if (sink && !callback) return {};
    std::string result(32768, '\0');
    int length = 0;
    for (int n = 0; n < budget; ++n) {
        if (interrupted(nullptr)) return {};
        auto token = llama_sampler_sample(sampler.get(), ctx.get(), -1);
        if (token == LLAMA_TOKEN_NULL) return {};
        if (llama_vocab_is_eog(vocab, token) || llama_vocab_is_control(vocab, token)) break;
        generated.push_back(token);
        length = llama_detokenize(vocab, generated.data(), static_cast<int>(generated.size()),
                                   result.data(), static_cast<int>(result.size()), true, false);
        if (length < 0) return {};
        if (callback && length && !interrupted(nullptr)) {
            auto bytes = env->NewByteArray(length);
            if (!bytes) return {};
            env->SetByteArrayRegion(bytes, 0, length, reinterpret_cast<const jbyte *>(result.data()));
            if (!env->ExceptionCheck()) env->CallVoidMethod(sink, callback, bytes);
            env->DeleteLocalRef(bytes);
            if (env->ExceptionCheck() || interrupted(nullptr)) return {};
        }
        if (n + 1 < budget && llama_decode(ctx.get(), llama_batch_get_one(&token, 1)) != 0) return {};
    }
    if (generated.empty() || interrupted(nullptr)) return {};
    if (length <= 0) return {};
    result.resize(length);
    return result;
}
} // namespace

extern "C" JNIEXPORT jboolean JNICALL
Java_tr_saglikdostum_Llm_nativeLoad(JNIEnv *env, jobject, jbyteArray bytes) {
    try {
        std::lock_guard<std::mutex> lock(gate);
        stop.store(false);
#if defined(__ANDROID__) && defined(__aarch64__)
        if (!(getauxval(AT_HWCAP) & HWCAP_ASIMDDP)) return JNI_FALSE;
#endif
        const std::string path = readBytes(env, bytes, 4096);
        if (path.empty()) return JNI_FALSE;
        if (model && loadedPath == path) return JNI_TRUE;
        std::call_once(backend, [] {
            llama_log_set(silence, nullptr);
            llama_backend_init();
        });
        model.reset();
        loadedPath.clear();
        auto params = llama_model_default_params();
        params.n_gpu_layers = 0;
        params.use_mmap = true;
        params.use_mlock = false;
        params.use_extra_bufts = false;
        params.progress_callback = keepLoading;
        Model next{llama_model_load_from_file(path.c_str(), params), llama_model_free};
        if (!next || interrupted(nullptr)) return JNI_FALSE;
        char arch[64] = {};
        if (llama_model_meta_val_str(next.get(), "general.architecture", arch, sizeof(arch)) <= 0 ||
            std::string(arch) != "gemma3") return JNI_FALSE;
        loadedPath = path;
        model = std::move(next);
        return JNI_TRUE;
    } catch (...) {
        return JNI_FALSE;
    }
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_tr_saglikdostum_Llm_nativeGenerate(JNIEnv *env, jobject, jbyteArray bytes, jint maximum, jint threads, jobject sink) {
    try {
        std::lock_guard<std::mutex> lock(gate);
        stop.store(false);
        auto answer = infer(env, sink, readBytes(env, bytes, 65536), maximum, threads);
        if (answer.empty() || interrupted(nullptr)) return nullptr;
        auto data = env->NewByteArray(static_cast<jsize>(answer.size()));
        if (data) env->SetByteArrayRegion(data, 0, static_cast<jsize>(answer.size()),
                                          reinterpret_cast<const jbyte *>(answer.data()));
        return data;
    } catch (...) {
        return nullptr;
    }
}

extern "C" JNIEXPORT void JNICALL
Java_tr_saglikdostum_Llm_cancel(JNIEnv *, jobject) {
    stop.store(true);
}

extern "C" JNIEXPORT void JNICALL
Java_tr_saglikdostum_Llm_close(JNIEnv *, jobject) {
    stop.store(true);
    std::lock_guard<std::mutex> lock(gate);
    model.reset();
    loadedPath.clear();
}
