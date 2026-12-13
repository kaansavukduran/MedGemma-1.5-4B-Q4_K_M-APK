#include <jni.h>
#include <llama.h>
#include <mtmd-helper.h>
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

constexpr int maxPromptBytes = 262144;
constexpr int kBatch = 128;
std::mutex gate;
std::once_flag backend;
std::atomic<bool> stop{false};
Model model{nullptr, llama_model_free};
std::string loadedPath;
bool gemma = false; // Protected by gate, like the loaded model.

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
std::string infer(JNIEnv *env, jobject sink, const std::string &prompt, int maxTokens, int threads, bool thinking,
                  jobjectArray rgb, jintArray dimensions, const std::string &projector, int context, float temperature) {
    if (context != 8192 && context != 16384) return {};
    const int kContextLimit = context;
    if (!model || prompt.empty() || maxTokens <= 0) return {};
    const auto *vocab = llama_model_get_vocab(model.get());
    if (gemma) thinking = false;
    // Dictated or pasted text must not introduce control tokens.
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
    const std::string system = split == std::string::npos ? "" :
        "<|im_start|>system\n" + prompt.substr(0,split) + "<|im_end|>\n";
    const auto user = gemma || split == std::string::npos ? prompt : prompt.substr(split+1);
    const std::string prefix = gemma ? "<start_of_turn>user\n" : system + "<|im_start|>user\n";
    const std::string suffix = gemma ? "<end_of_turn>\n<start_of_turn>model\n" :
        std::string("<|im_end|>\n<|im_start|>assistant\n") +
        (thinking ? "<think>\n" : "<think>\n\n</think>\n\n");
    std::unique_ptr<mtmd_context, decltype(&mtmd_free)> vision(nullptr, mtmd_free);
    std::unique_ptr<mtmd_input_chunks, decltype(&mtmd_input_chunks_free)> chunks(nullptr, mtmd_input_chunks_free);
    if (rgb) {
        const int count=env->GetArrayLength(rgb);
        if (count<1 || count>4 || !dimensions || env->GetArrayLength(dimensions)!=2*count || projector.empty()) return {};
        jint sizes[8];
        env->GetIntArrayRegion(dimensions,0,2*count,sizes);
        if (env->ExceptionCheck()) return {};
        auto config = mtmd_context_params_default();
        config.use_gpu = config.print_timings = config.warmup = false;
        config.n_threads = std::clamp(threads, 1, 6);
        config.image_min_tokens = 64;
        config.image_max_tokens = 384;
        vision.reset(mtmd_init_from_file(projector.c_str(), model.get(), config));
        if (!vision || !mtmd_support_vision(vision.get()) || interrupted(nullptr)) return {};
        using Bitmap=std::unique_ptr<mtmd_bitmap, decltype(&mtmd_bitmap_free)>;
        std::vector<Bitmap> bitmaps;
        std::vector<const mtmd_bitmap *> images;
        std::string markers;
        for (int n=0; n<count; ++n) {
            const int width=sizes[n*2], height=sizes[n*2+1];
            if(width<1 || height<1 || width>768 || height>768 || interrupted(nullptr)) return {};
            auto data=static_cast<jbyteArray>(env->GetObjectArrayElement(rgb,n));
            if (!data || env->GetArrayLength(data)!=width*height*3) return {};
            std::vector<unsigned char> pixels(width*height*3);
            env->GetByteArrayRegion(data,0,pixels.size(),reinterpret_cast<jbyte *>(pixels.data()));
            env->DeleteLocalRef(data);
            if (env->ExceptionCheck()) return {};
            bitmaps.emplace_back(mtmd_bitmap_init(width,height,pixels.data()),mtmd_bitmap_free);
            if(!bitmaps.back()) return {};
            images.push_back(bitmaps.back().get());
            if(count>1) markers+="Görsel "+std::to_string(n+1)+": ";
            markers+=mtmd_default_marker();
            markers+="\n";
        }
        chunks.reset(mtmd_input_chunks_init());
        // mtmd parses all special tokens together. Escape user and history delimiters.
        auto safe = user;
        std::replace(safe.begin(),safe.end(),'<',' ');
        const auto content = prefix + markers + safe + suffix;
        mtmd_input_text text{content.c_str(),gemma,true};
        if (!chunks || mtmd_tokenize(vision.get(),chunks.get(),&text,images.data(),images.size())) return {};
        used = static_cast<int>(mtmd_helper_get_n_tokens(chunks.get()));
    } else {
        if (gemma) {
            const auto bos = llama_vocab_bos(vocab);
            if (bos == LLAMA_TOKEN_NULL) return {};
            input[used++] = bos;
        }
        if (!append(prefix,true) || !append(user,false) || !append(suffix,true)) return {};
    }

    llama_token closeTag = LLAMA_TOKEN_NULL, openTag = LLAMA_TOKEN_NULL;
    if (!gemma && (llama_tokenize(vocab,"</think>",8,&closeTag,1,false,true)!=1 ||
        llama_tokenize(vocab,"<think>",7,&openTag,1,false,true)!=1)) return {};
    // Separate budgets so a long reasoning phase cannot consume the answer.
    const int budget = std::min(maxTokens, 2048);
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
    if (vision) {
        llama_pos past = 0;
        if (interrupted(nullptr) ||
            mtmd_helper_eval_chunks(vision.get(),ctx.get(),chunks.get(),0,0,kBatch,true,&past)) return {};
        chunks.reset();
        vision.reset();
    } else for (int offset = 0; offset < used; offset += kBatch) {
        auto batch = llama_batch_get_one(input.data() + offset, std::min(used - offset, kBatch));
        if (interrupted(nullptr) || llama_decode(ctx.get(), batch) != 0) return {};
    }

    Sampler sampler{llama_sampler_chain_init(llama_sampler_chain_default_params()), llama_sampler_free};
    if (!sampler) return {};
    if (temperature > 0.0f) {
        llama_sampler_chain_add(sampler.get(),llama_sampler_init_top_k(40));
        llama_sampler_chain_add(sampler.get(),llama_sampler_init_top_p(0.92f,1));
        llama_sampler_chain_add(sampler.get(),llama_sampler_init_temp(std::min(temperature,1.2f)));
        llama_sampler_chain_add(sampler.get(),llama_sampler_init_dist(LLAMA_DEFAULT_SEED));
    } else {
        llama_sampler_chain_add(sampler.get(),llama_sampler_init_greedy());
    }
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
    auto callback = sink ? env->GetMethodID(env->GetObjectClass(sink), "onBytes", "([B)Z") : nullptr;
    if (sink && !callback) return {};
    std::string result(65536, '\0');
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
        if (length >= 20000) break;
        if (callback && length && !interrupted(nullptr)) {
            auto bytes = env->NewByteArray(length);
            if (!bytes) return {};
            env->SetByteArrayRegion(bytes, 0, length, reinterpret_cast<const jbyte *>(result.data()));
            const bool complete = !env->ExceptionCheck() && env->CallBooleanMethod(sink, callback, bytes);
            env->DeleteLocalRef(bytes);
            if (env->ExceptionCheck() || interrupted(nullptr)) return {};
            if (complete) break;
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
            mtmd_helper_log_set(silence, nullptr);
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
            (std::string(arch) != "qwen35" && std::string(arch) != "gemma3")) return JNI_FALSE;
        gemma = std::string(arch) == "gemma3";
        loadedPath = path;
        model = std::move(next);
        return JNI_TRUE;
    } catch (...) {
        return JNI_FALSE;
    }
}

extern "C" JNIEXPORT jint JNICALL
Java_tr_saglikdostum_Llm_nativeCount(JNIEnv *env, jobject, jbyteArray bytes) {
    try {
        std::lock_guard<std::mutex> lock(gate);
        const auto input=readBytes(env,bytes,maxPromptBytes);
        if (!model || input.empty()) return -1;
        const auto n=llama_tokenize(llama_model_get_vocab(model.get()),input.data(),
            static_cast<int>(input.size()),nullptr,0,false,false);
        return n<0 ? -n : n;
    } catch (...) { return -1; }
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_tr_saglikdostum_Llm_nativeGenerate(JNIEnv *env, jobject, jbyteArray bytes, jint maximum, jint threads, jboolean thinking, jobject sink,
                                        jobjectArray rgb, jintArray dimensions, jbyteArray projector, jint context, jfloat temperature) {
    try {
        std::lock_guard<std::mutex> lock(gate);
        stop.store(false);
        auto answer = infer(env, sink, readBytes(env, bytes, maxPromptBytes), maximum, threads, thinking == JNI_TRUE,
                            rgb, dimensions, readBytes(env,projector,4096), context, temperature);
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
