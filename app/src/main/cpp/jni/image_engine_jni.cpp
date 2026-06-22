#include <jni.h>

#include <string>
#include <vector>

#include "codec/jpeg_decoder.hpp"

extern "C" {

JNIEXPORT jstring JNICALL
Java_com_lhh_imagenvideoprocessingapp_native_NativeImageEngine_nativeGetVersion(
    JNIEnv* env,
    jclass /* clazz */) {
    return env->NewStringUTF(codec::engineVersion());
}

JNIEXPORT jobject JNICALL
Java_com_lhh_imagenvideoprocessingapp_native_NativeImageEngine_nativeDecodeJpegFile(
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

}  // extern "C"
