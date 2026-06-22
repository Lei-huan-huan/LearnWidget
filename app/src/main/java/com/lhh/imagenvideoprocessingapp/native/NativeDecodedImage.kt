package com.lhh.imagenvideoprocessingapp.native

data class NativeDecodedImage(
    val rgba: ByteArray,
    val width: Int,
    val height: Int,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as NativeDecodedImage
        if (width != other.width) return false
        if (height != other.height) return false
        if (!rgba.contentEquals(other.rgba)) return false
        return true
    }

    override fun hashCode(): Int {
        var result = rgba.contentHashCode()
        result = 31 * result + width
        result = 31 * result + height
        return result
    }
}
