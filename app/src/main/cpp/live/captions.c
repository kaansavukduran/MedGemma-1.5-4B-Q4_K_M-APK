#include <jni.h>
#include <stdint.h>
#include <string.h>

// Vosk C ABI. The Kotlin preview worker owns one recognizer at a time.
typedef struct VoskModel VoskModel;
typedef struct VoskRecognizer VoskRecognizer;
extern void vosk_set_log_level(int);
extern VoskModel *vosk_model_new(const char *);
extern void vosk_model_free(VoskModel *);
extern VoskRecognizer *vosk_recognizer_new(VoskModel *, float);
extern int vosk_recognizer_accept_waveform_s(VoskRecognizer *, const short *, int);
extern const char *vosk_recognizer_result(VoskRecognizer *);
extern const char *vosk_recognizer_partial_result(VoskRecognizer *);
extern void vosk_recognizer_free(VoskRecognizer *);

JNIEXPORT jlong JNICALL Java_tr_saglikdostum_Captions_open(JNIEnv *env, jobject obj, jstring path) {
    vosk_set_log_level(-1);
    const char *dir = (*env)->GetStringUTFChars(env, path, NULL);
    if (!dir) return 0;
    VoskModel *model = vosk_model_new(dir);
    (*env)->ReleaseStringUTFChars(env, path, dir);
    if (!model) return 0;
    VoskRecognizer *decoder = vosk_recognizer_new(model, 16000.f);
    vosk_model_free(model); // the recognizer retains its own reference
    return (jlong)(intptr_t)decoder;
}
JNIEXPORT jbyteArray JNICALL Java_tr_saglikdostum_Captions_feed(JNIEnv *env, jobject obj, jlong handle, jshortArray frame) {
    VoskRecognizer *decoder = (VoskRecognizer *)(intptr_t)handle;
    jsize n = (*env)->GetArrayLength(env, frame);
    jshort *samples = (*env)->GetShortArrayElements(env, frame, NULL);
    if (!samples) return NULL;
    int end = vosk_recognizer_accept_waveform_s(decoder, samples, n);
    (*env)->ReleaseShortArrayElements(env, frame, samples, JNI_ABORT);
    if (end < 0) return NULL;
    const char *json = end ? vosk_recognizer_result(decoder) : vosk_recognizer_partial_result(decoder);
    if (!json) return NULL;
    jsize size = (jsize)strlen(json);
    jbyteArray out = (*env)->NewByteArray(env, size);
    if (out) (*env)->SetByteArrayRegion(env, out, 0, size, (const jbyte *)json);
    return out;
}
JNIEXPORT void JNICALL Java_tr_saglikdostum_Captions_close(JNIEnv *env, jobject obj, jlong handle) {
    if (handle) vosk_recognizer_free((VoskRecognizer *)(intptr_t)handle);
}
