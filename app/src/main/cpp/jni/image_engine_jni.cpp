#include <jni.h>

#include <string>
#include <vector>

#include "codec/jpeg_decoder.hpp"

namespace {

jstring nativeGetVersion(JNIEnv* env, jclass /* clazz */) {
    return env->NewStringUTF(codec::engineVersion());
}

jobject nativeDecodeJpegFile(
    JNIEnv* env,
    jclass /* clazz */,
    jstring path,
    jint maxWidth,
    jint maxHeight) {
    if (path == nullptr) {
        return nullptr;
    }

    const char* pathChars = env->GetStringUTFChars(path, nullptr);
    if (pathChars == nullptr) {
        return nullptr;
    }
    const std::string filePath(pathChars);
    env->ReleaseStringUTFChars(path, pathChars);

    codec::DecodedImage decoded;
    std::string error;
    if (!codec::decodeJpegFile(filePath, maxWidth, maxHeight, decoded, error)) {
        return nullptr;
    }

    jbyteArray rgbaArray = env->NewByteArray(static_cast<jsize>(decoded.rgba.size()));
    if (rgbaArray == nullptr) {
        return nullptr;
    }
    env->SetByteArrayRegion(
        rgbaArray,
        0,
        static_cast<jsize>(decoded.rgba.size()),
        reinterpret_cast<const jbyte*>(decoded.rgba.data()));

    jclass resultClass = env->FindClass(
        "com/lhh/imagenvideoprocessingapp/native/NativeDecodedImage");
    if (resultClass == nullptr) {
        return nullptr;
    }

    jmethodID constructor = env->GetMethodID(
        resultClass,
        "<init>",
        "([BII)V");
    if (constructor == nullptr) {
        return nullptr;
    }

    return env->NewObject(
        resultClass,
        constructor,
        rgbaArray,
        decoded.width,
        decoded.height);
}

static const JNINativeMethod kNativeImageEngineMethods[] = {
    {
        "nativeGetVersion",
        "()Ljava/lang/String;",
        reinterpret_cast<void*>(nativeGetVersion),
    },
    {
        "nativeDecodeJpegFile",
        "(Ljava/lang/String;II)Lcom/lhh/imagenvideoprocessingapp/native/NativeDecodedImage;",
        reinterpret_cast<void*>(nativeDecodeJpegFile),
    },
};

}  // namespace

extern "C" JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void* /* reserved */) {
    JNIEnv* env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK) {
        return JNI_ERR;
    }

    jclass clazz = env->FindClass("com/lhh/imagenvideoprocessingapp/native/NativeImageEngine");
    if (clazz == nullptr) {
        return JNI_ERR;
    }

    const int methodCount = static_cast<int>(
        sizeof(kNativeImageEngineMethods) / sizeof(kNativeImageEngineMethods[0]));
    if (env->RegisterNatives(clazz, kNativeImageEngineMethods, methodCount) < 0) {
        return JNI_ERR;
    }

    return JNI_VERSION_1_6;
}
