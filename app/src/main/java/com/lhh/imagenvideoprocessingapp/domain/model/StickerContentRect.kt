package com.lhh.imagenvideoprocessingapp.domain.model

/**
 * 贴图内有效内容区域，归一化坐标 0~1（相对 bitmap 宽高）。
 */
data class StickerContentRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
) {
    val width: Float get() = (right - left).coerceAtLeast(0.001f)
    val height: Float get() = (bottom - top).coerceAtLeast(0.001f)
}
