package com.lhh.imagenvideoprocessingapp.domain.model

import android.graphics.Bitmap

enum class StickerFilter {
    NONE,
    GRAYSCALE,
    WARM,
    COOL,
    VINTAGE,
}

data class StickerTransform(
    /** 画布归一化坐标 0~1 */
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
    val scale: Float = 1f,
    /** 度数 */
    val rotation: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
)

data class StickerItem(
    val id: String,
    val bitmap: Bitmap,
    val sourceBitmap: Bitmap = bitmap,
    val transform: StickerTransform = StickerTransform(),
    val zIndex: Int = 0,
    val filter: StickerFilter = StickerFilter.NONE,
    val hasBorder: Boolean = false,
    /** 有效内容区域（排除透明/白边），用于框选与渲染尺寸 */
    val contentRect: StickerContentRect = StickerContentRect(),
    /** bitmap 变更时递增，用于 GL 纹理刷新 */
    val textureRevision: Int = 0,
)

data class StickerScene(
    val stickers: List<StickerItem> = emptyList(),
    val selectedId: String? = null,
    val backgroundColor: Int = 0xFFFFFFFF.toInt(),
)
