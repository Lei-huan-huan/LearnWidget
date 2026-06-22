package com.lhh.imagenvideoprocessingapp.native

object NativeImageEngine {
    init {
        System.loadLibrary("imagenvideoprocessingapp")
    }

    fun getVersion(): String = nativeGetVersion()

    fun decodeJpegFile(path: String, maxWidth: Int, maxHeight: Int): NativeDecodedImage? {
        return nativeDecodeJpegFile(path, maxWidth, maxHeight)
    }

    private external fun nativeGetVersion(): String

    private external fun nativeDecodeJpegFile(
        path: String,
        maxWidth: Int,
        maxHeight: Int,
    ): NativeDecodedImage?
}
