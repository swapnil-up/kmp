#include <jni.h>
#include <android/asset_manager.h>
#include <android/asset_manager_jni.h>
#include <android/log.h>
#include <stdlib.h>
#include <string.h>
#include "whisper.h"

#define UNUSED(x) (void)(x)
#define TAG "WhisperNative"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)

static JavaVM *g_vm = NULL;
static jobject g_progress_callback = NULL;
static jmethodID g_progress_callback_method = NULL;

JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm, void *reserved) {
    UNUSED(reserved);
    g_vm = vm;
    return JNI_VERSION_1_6;
}

JNIEXPORT jlong JNICALL
Java_com_localscribe_transcription_JniWhisperNative_initContextJni(
        JNIEnv *env, jobject thiz, jstring model_path_str) {
    UNUSED(thiz);
    const char *model_path_chars = (*env)->GetStringUTFChars(env, model_path_str, NULL);
    struct whisper_context *context = whisper_init_from_file_with_params(
        model_path_chars, whisper_context_default_params());
    (*env)->ReleaseStringUTFChars(env, model_path_str, model_path_chars);
    return (jlong) context;
}

JNIEXPORT void JNICALL
Java_com_localscribe_transcription_JniWhisperNative_freeContextJni(
        JNIEnv *env, jobject thiz, jlong context_ptr) {
    UNUSED(env);
    UNUSED(thiz);
    struct whisper_context *context = (struct whisper_context *) context_ptr;
    whisper_free(context);
}

static volatile int g_aborted = 0;

static bool abort_callback(void * user_data) {
    UNUSED(user_data);
    return g_aborted != 0;
}

static void whisper_progress_callback_fn(
        struct whisper_context *ctx, struct whisper_state *state, int progress, void *user_data) {
    UNUSED(ctx);
    UNUSED(state);
    UNUSED(user_data);
    if (g_progress_callback == NULL) return;

    JNIEnv *env;
    if ((*g_vm)->GetEnv(g_vm, (void**) &env, JNI_VERSION_1_6) != JNI_OK) {
        (*g_vm)->AttachCurrentThreadAsDaemon(g_vm, &env, NULL);
    }

    (*env)->CallVoidMethod(env, g_progress_callback, g_progress_callback_method, progress);
}

JNIEXPORT void JNICALL
Java_com_localscribe_transcription_JniWhisperNative_fullTranscribeJni(
        JNIEnv *env, jobject thiz, jlong context_ptr, jfloatArray audio_data, jobject callback) {
    UNUSED(thiz);
    struct whisper_context *context = (struct whisper_context *) context_ptr;
    jfloat *audio_data_arr = (*env)->GetFloatArrayElements(env, audio_data, NULL);
    const jsize audio_data_length = (*env)->GetArrayLength(env, audio_data);

    struct whisper_full_params params = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    params.print_realtime = false;
    params.print_progress = false;
    params.print_timestamps = false;
    params.print_special = false;
    params.translate = false;
    params.language = "en";
    params.n_threads = 4;
    params.offset_ms = 0;
    params.no_context = true;
    params.single_segment = false;
    params.abort_callback = abort_callback;
    params.abort_callback_user_data = NULL;

    if (callback != NULL) {
        jclass cbClass = (*env)->GetObjectClass(env, callback);
        g_progress_callback_method = (*env)->GetMethodID(env, cbClass, "onProgress", "(I)V");
        g_progress_callback = (*env)->NewGlobalRef(env, callback);
        params.progress_callback = whisper_progress_callback_fn;
        params.progress_callback_user_data = NULL;
    } else {
        g_progress_callback = NULL;
        params.progress_callback = NULL;
    }

    g_aborted = 0;
    whisper_reset_timings(context);

    int ret = whisper_full(context, params, audio_data_arr, audio_data_length);
    if (ret != 0) {
        LOGI("whisper_full failed with code %d", ret);
    }

    if (g_progress_callback != NULL) {
        (*env)->DeleteGlobalRef(env, g_progress_callback);
        g_progress_callback = NULL;
        g_progress_callback_method = NULL;
    }

    (*env)->ReleaseFloatArrayElements(env, audio_data, audio_data_arr, JNI_ABORT);
}

JNIEXPORT void JNICALL
Java_com_localscribe_transcription_JniWhisperNative_cancelTranscribeJni(
        JNIEnv *env, jobject thiz) {
    UNUSED(env);
    UNUSED(thiz);
    g_aborted = 1;
}

JNIEXPORT jint JNICALL
Java_com_localscribe_transcription_JniWhisperNative_getTextSegmentCountJni(
        JNIEnv *env, jobject thiz, jlong context_ptr) {
    UNUSED(env);
    UNUSED(thiz);
    struct whisper_context *context = (struct whisper_context *) context_ptr;
    return whisper_full_n_segments(context);
}

JNIEXPORT jstring JNICALL
Java_com_localscribe_transcription_JniWhisperNative_getTextSegmentJni(
        JNIEnv *env, jobject thiz, jlong context_ptr, jint index) {
    UNUSED(thiz);
    struct whisper_context *context = (struct whisper_context *) context_ptr;
    const char *text = whisper_full_get_segment_text(context, index);
    return (*env)->NewStringUTF(env, text);
}
