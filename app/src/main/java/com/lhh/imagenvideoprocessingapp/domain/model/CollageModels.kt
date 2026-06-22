package com.lhh.imagenvideoprocessingapp.domain.model

data class CollageLayoutTemplate(
    val id: String,
    val name: String,
    val rows: Int,
    val cols: Int,
) {
    val cellCount: Int get() = rows * cols
}

data class CellTransform(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
)

data class CollageRenderData(
    val layout: CollageLayoutTemplate,
    val bitmaps: List<android.graphics.Bitmap?>,
    val transforms: List<CellTransform>,
    val gapPx: Float,
    val backgroundColor: Int,
    val selectedCellIndex: Int,
)
