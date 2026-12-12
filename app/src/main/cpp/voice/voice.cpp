#include <jni.h>
#include <espeak-ng/espeak_ng.h>
#include <espeak-ng/speak_lib.h>
#include <algorithm>
#include <string>
#include <vector>

namespace {
// All entry points are serialized by Voice on the worker thread.
thread_local std::vector<jshort>* dest = nullptr;
int receive(short* data, int count, espeak_EVENT*) {
    if (data && count > 0 && dest) {
        if (dest->size() + count > 22050 * 90) return 1;
        dest->insert(dest->end(), data, data + count);
    }
    return 0;
}
std::string input(JNIEnv* env, jbyteArray bytes) {
    auto size = env->GetArrayLength(bytes);
    std::string str(size, '\0');
    env->GetByteArrayRegion(bytes, 0, size, reinterpret_cast<jbyte*>(str.data()));
    return str;
}
// Reconstruct punctuation stripped by eSpeak's clause parser (translate.h).
const char* boundary(int term) {
    switch (term & 0xfffff) {
        case 0x80000 + 40: return ". ";
        case 0x82000 + 40: return "? ";
        case 0x83000 + 45: return "! ";
        case 0x41000 + 20: return ", ";
        case 0x41000 + 30: return "; ";
        case 0x40000 + 30: return ": ";
        default: return " ";
    }
}
}

extern "C" JNIEXPORT jboolean JNICALL
Java_tr_saglikdostum_Voice_initEngine(JNIEnv* env, jobject, jbyteArray root) {
    auto path = input(env, root);
    espeak_ng_InitializePath(path.c_str());
    espeak_ng_ERROR_CONTEXT err = nullptr;
    if (espeak_ng_Initialize(&err) != ENS_OK) {
        espeak_ng_ClearErrorContext(&err);
        return JNI_FALSE;
    }
    if (espeak_ng_InitializeOutput(ENOUTPUT_MODE_SYNCHRONOUS, 60, nullptr) != ENS_OK ||
        espeak_ng_GetSampleRate() != 22050 || espeak_SetVoiceByName("tr+m3") != EE_OK)
        return JNI_FALSE;
    espeak_SetSynthCallback(receive);
    return JNI_TRUE;
}

extern "C" JNIEXPORT jshortArray JNICALL
Java_tr_saglikdostum_Voice_speak(JNIEnv* env, jobject, jbyteArray bytes, jint rate) {
    auto text = input(env, bytes);
    if (espeak_SetVoiceByName("tr+m3") != EE_OK ||
        espeak_SetParameter(espeakRATE, std::clamp<int>(rate, 90, 230), 0) != EE_OK)
        return nullptr;
    std::vector<jshort> samples;
    dest = &samples;
    auto status = espeak_Synth(text.c_str(), text.size() + 1, 0, POS_CHARACTER, 0,
                               espeakCHARS_UTF8 | espeakENDPAUSE, nullptr, nullptr);
    dest = nullptr;
    if (status != EE_OK || samples.empty()) return nullptr;
    auto out = env->NewShortArray(samples.size());
    if (out) env->SetShortArrayRegion(out, 0, samples.size(), samples.data());
    std::fill(samples.begin(), samples.end(), 0);
    return out;
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_tr_saglikdostum_Voice_phonemes(JNIEnv* env, jobject, jbyteArray bytes) {
    if (espeak_SetVoiceByName("tr") != EE_OK) return nullptr;
    auto text = input(env, bytes);
    const void* p = text.c_str();
    std::string result;
    while (p) {
        int term = 0;
        const auto* last = p;
        const auto* ipa = espeak_TextToPhonemesWithTerminator(
            &p, espeakCHARS_UTF8, espeakPHONEMES_IPA, &term);
        if (ipa) result.append(ipa).append(boundary(term));
        if (p == last) break;
    }
    auto out = env->NewByteArray(result.size());
    if (out) env->SetByteArrayRegion(out, 0, result.size(), reinterpret_cast<const jbyte*>(result.data()));
    return out;
}

extern "C" JNIEXPORT void JNICALL
Java_tr_saglikdostum_Voice_shutdown(JNIEnv*, jobject) {
    espeak_ng_Terminate();
}
