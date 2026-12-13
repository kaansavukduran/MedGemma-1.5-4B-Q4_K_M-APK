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

constexpr int kContextLimit = 3584;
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
std::string infer(JNIEnv *env, jobject sink, const std::string &prompt, int maxTokens, int threads, bool thinking) {
    if (!model || prompt.empty() || maxTokens <= 0) return {};
    const auto *vocab = llama_model_get_vocab(model.get());
    // Qwen3.5 ChatML. Dictated or pasted text must not introduce control tokens.
    std::vector<llama_token> input(kContextLimit);
    int used = 0;
    const auto append = [&](const std::string &text, bool parseSpecial) {
        int count = llama_tokenize(vocab, text.data(), static_cast<int>(text.size()),
                                   input.data() + used, kContextLimit - used, false, parseSpecial);
        if (count <= 0) return false;
        used += count;
        return true;
    };
    // Answers.prompt supplies one trusted line of instructions before the user message.
    const auto split = prompt.find('\n');
    if (split != std::string::npos &&
        (!append("<|im_start|>system\n",true) || !append(prompt.substr(0,split),false) ||
         !append("<|im_end|>\n",true))) return {};
    if (!append("<|im_start|>user\n", true) ||
        !append(split == std::string::npos ? prompt : prompt.substr(split+1), false) ||
        !append("<|im_end|>\n<|im_start|>assistant\n", true) ||
        !append(thinking ? "<think>\n" : "<think>\n\n</think>\n\n", true)) return {};

    llama_token closeTag, openTag;
    if (llama_tokenize(vocab,"</think>",8,&closeTag,1,false,true)!=1 ||
        llama_tokenize(vocab,"<think>",7,&openTag,1,false,true)!=1) return {};
    // Separate budgets so a long reasoning phase cannot consume the answer.
    const int budget = std::min(maxTokens, 384);
    const int extra = thinking ? 128 : 0;
    const int total = used + budget + extra + 96;
    if (total > kContextLimit || interrupted(nullptr)) return {};

    auto params = llama_context_default_params();
    params.n_ctx = ((total + 255) / 256) * 256;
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
    // Consume reasoning inside the native context. Only answer tokens are ever
    // detokenized, sent over JNI, read aloud, or persisted in a conversation.
    if (thinking) {
        bool finished = false;
        for (int step = 0; step < extra; ++step) {
            if (interrupted(nullptr)) return {};
            auto next = llama_sampler_sample(sampler.get(),ctx.get(),-1);
            if (next == LLAMA_TOKEN_NULL) return {};
            if (next == closeTag) { finished = true; break; }
            if (llama_vocab_is_eog(vocab,next) || llama_vocab_is_control(vocab,next)) break;
            if (llama_decode(ctx.get(),llama_batch_get_one(&next,1)) != 0) return {};
        }
        // When the device budget is reached, end the entire assistant turn.
        // A fresh, non-thinking answer turn can use the same context, but no
        // intermediate tokens enter the response or the Java callback.
        const std::string suffixText = finished ? "</think>\n\n" :
            "\n</think>\n<|im_end|>\n<|im_start|>user\n"
            "İlk soruma sadece kısa Türkçe cevabı yaz. Açıklama adımlarını ve talimatları tekrarlama."
            "<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";
        llama_token suffix[96];
        const int count = llama_tokenize(vocab,suffixText.data(),static_cast<int>(suffixText.size()),suffix,96,false,true);
        if (count < 1 || interrupted(nullptr) ||
            llama_decode(ctx.get(),llama_batch_get_one(suffix,count)) != 0) return {};
    }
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
        if (token == openTag || token == closeTag) return {};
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
            std::string(arch) != "qwen35") return JNI_FALSE;
        loadedPath = path;
        model = std::move(next);
        return JNI_TRUE;
    } catch (...) {
        return JNI_FALSE;
    }
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_tr_saglikdostum_Llm_nativeGenerate(JNIEnv *env, jobject, jbyteArray bytes, jint maximum, jint threads, jboolean thinking, jobject sink) {
    try {
        std::lock_guard<std::mutex> lock(gate);
        stop.store(false);
        auto answer = infer(env, sink, readBytes(env, bytes, 65536), maximum, threads, thinking == JNI_TRUE);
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
