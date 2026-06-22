#include <jni.h>
#include <android/log.h>
#include <stdio.h>
#include "bitmap/BitmapOperation.h"
#include "beautify/MagicBeautify.h"

#define LOG_TAG "MagicJni"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

void jniInitMagicBeautify(JNIEnv* env, jclass /* clazz */, jobject handler) {
    JniBitmap* jniBitmap = reinterpret_cast<JniBitmap*>(env->GetDirectBufferAddress(handler));
    if (jniBitmap == nullptr || jniBitmap->_storedBitmapPixels == NULL) {
        LOGE("no bitmap data was stored. returning null...");
        return;
    }
    MagicBeautify::getInstance()->initMagicBeautify(jniBitmap);
}

void jniStartWhiteSkin(JNIEnv* /* env */, jclass /* clazz */, jfloat whiteLevel) {
    MagicBeautify::getInstance()->startWhiteSkin(whiteLevel);
}

void jniStartSkinSmooth(JNIEnv* /* env */, jclass /* clazz */, jfloat denoiseLevel) {
    const float sigma = 10 + denoiseLevel * denoiseLevel * 5;
    MagicBeautify::getInstance()->startSkinSmooth(sigma);
}

void jniUnInitMagicBeautify(JNIEnv* /* env */, jclass /* clazz */) {
    MagicBeautify::getInstance()->unInitMagicBeautify();
}

jobject jniStoreBitmapData(JNIEnv* env, jclass clazz, jobject bitmap) {
    return BitmapOperation::jniStoreBitmapData(env, clazz, bitmap);
}

void jniFreeBitmapData(JNIEnv* env, jclass clazz, jobject handle) {
    BitmapOperation::jniFreeBitmapData(env, clazz, handle);
}

jobject jniGetBitmapFromStoredBitmapData(JNIEnv* env, jclass clazz, jobject handle) {
    return BitmapOperation::jniGetBitmapFromStoredBitmapData(env, clazz, handle);
}

static const JNINativeMethod kMagicJniMethods[] = {
    {
        "jniInitMagicBeautify",
        "(Ljava/nio/ByteBuffer;)V",
        reinterpret_cast<void*>(jniInitMagicBeautify),
    },
    {
        "jniStartWhiteSkin",
        "(F)V",
        reinterpret_cast<void*>(jniStartWhiteSkin),
    },
    {
        "jniStartSkinSmooth",
        "(F)V",
        reinterpret_cast<void*>(jniStartSkinSmooth),
    },
    {
        "jniUnInitMagicBeautify",
        "()V",
        reinterpret_cast<void*>(jniUnInitMagicBeautify),
    },
    {
        "jniStoreBitmapData",
        "(Landroid/graphics/Bitmap;)Ljava/nio/ByteBuffer;",
        reinterpret_cast<void*>(jniStoreBitmapData),
    },
    {
        "jniFreeBitmapData",
        "(Ljava/nio/ByteBuffer;)V",
        reinterpret_cast<void*>(jniFreeBitmapData),
    },
    {
        "jniGetBitmapFromStoredBitmapData",
        "(Ljava/nio/ByteBuffer;)Landroid/graphics/Bitmap;",
        reinterpret_cast<void*>(jniGetBitmapFromStoredBitmapData),
    },
};

}  // namespace

extern "C" JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void* /* reserved */) {
    JNIEnv* env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK) {
        return JNI_ERR;
    }

    jclass clazz = env->FindClass("com/seu/magicfilter/beautify/MagicJni");
    if (clazz == nullptr) {
        return JNI_ERR;
    }

    const int methodCount = static_cast<int>(
        sizeof(kMagicJniMethods) / sizeof(kMagicJniMethods[0]));
    if (env->RegisterNatives(clazz, kMagicJniMethods, methodCount) < 0) {
        return JNI_ERR;
    }

    return JNI_VERSION_1_6;
}
