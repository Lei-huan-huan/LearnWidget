package com.lhh.imagenvideoprocessingapp.ui.sticker

import android.graphics.PointF
import android.graphics.RectF
import com.lhh.imagenvideoprocessingapp.domain.model.StickerItem
import kotlin.math.cos
import kotlin.math.sin

/** GL 与 overlay 共用的贴纸布局计算，保证框选与渲染一致。 */
object StickerLayoutEngine {

    const val BASE_WIDTH_FRACTION = 0.45f

    fun stickerSizePx(item: StickerItem, canvasWidth: Float, canvasHeight: Float): Pair<Float, Float> {
        return stickerSizePx(
            bitmapWidth = item.bitmap.width,
            bitmapHeight = item.bitmap.height,
            scale = item.transform.scale,
            canvasWidth = canvasWidth,
        )
    }

    fun stickerSizePx(
        bitmapWidth: Int,
        bitmapHeight: Int,
        scale: Float,
        canvasWidth: Float,
    ): Pair<Float, Float> {
        val w = bitmapWidth.coerceAtLeast(1)
        val h = bitmapHeight.coerceAtLeast(1)
        val aspect = h.toFloat() / w.toFloat()
        val baseWidth = canvasWidth * BASE_WIDTH_FRACTION * scale
        return baseWidth to baseWidth * aspect
    }

    /** 位图按生成时像素 1:1 显示（32sp 字即屏幕 32sp）。 */
    fun intrinsicDisplayScale(bitmapWidth: Int, canvasWidth: Float): Float {
        val canvasW = canvasWidth.coerceAtLeast(1f)
        return bitmapWidth.coerceAtLeast(1) / (canvasW * BASE_WIDTH_FRACTION)
    }

    fun stickerCenterPx(item: StickerItem, canvasWidth: Float, canvasHeight: Float): PointF {
        return PointF(item.transform.centerX * canvasWidth, item.transform.centerY * canvasHeight)
    }

    fun stickerCorners(item: StickerItem, canvasWidth: Float, canvasHeight: Float): List<PointF> {
        val (width, height) = stickerSizePx(item, canvasWidth, canvasHeight)
        val center = stickerCenterPx(item, canvasWidth, canvasHeight)
        return localCorners(width, height).map { point ->
            rotateAndTranslate(point, center.x, center.y, item.transform.rotation)
        }
    }

    fun computeBounds(item: StickerItem, canvasWidth: Float, canvasHeight: Float): RectF {
        val bounds = RectF()
        stickerCorners(item, canvasWidth, canvasHeight).forEach { bounds.union(it.x, it.y) }
        return bounds
    }

    private fun localCorners(width: Float, height: Float): List<PointF> {
        val halfW = width / 2f
        val halfH = height / 2f
        return listOf(
            PointF(-halfW, -halfH),
            PointF(halfW, -halfH),
            PointF(halfW, halfH),
            PointF(-halfW, halfH),
        )
    }

    private fun rotateAndTranslate(
        point: PointF,
        centerX: Float,
        centerY: Float,
        rotationDeg: Float,
    ): PointF {
        val radians = Math.toRadians(rotationDeg.toDouble())
        val cosA = cos(radians).toFloat()
        val sinA = sin(radians).toFloat()
        return PointF(
            centerX + point.x * cosA - point.y * sinA,
            centerY + point.x * sinA + point.y * cosA,
        )
    }
}
