package com.lhh.imagenvideoprocessingapp.ui.sticker

import android.graphics.PointF
import android.graphics.RectF
import com.lhh.imagenvideoprocessingapp.domain.model.StickerItem
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object StickerMath {

    const val HANDLE_RADIUS_DP = 22f
    const val DELETE_HANDLE = 0
    const val TRANSFORM_HANDLE = 1

    @Deprecated("Use TRANSFORM_HANDLE", ReplaceWith("TRANSFORM_HANDLE"))
    const val ROTATION_HANDLE = TRANSFORM_HANDLE

    fun stickerSizePx(item: StickerItem, canvasWidth: Float, canvasHeight: Float): Pair<Float, Float> {
        return StickerLayoutEngine.stickerSizePx(item, canvasWidth, canvasHeight)
    }

    fun stickerCenterPx(item: StickerItem, canvasWidth: Float, canvasHeight: Float): PointF {
        return StickerLayoutEngine.stickerCenterPx(item, canvasWidth, canvasHeight)
    }

    fun computeBounds(item: StickerItem, canvasWidth: Float, canvasHeight: Float): RectF {
        return StickerLayoutEngine.computeBounds(item, canvasWidth, canvasHeight)
    }

    fun handleCenter(
        item: StickerItem,
        canvasWidth: Float,
        canvasHeight: Float,
        handleType: Int,
    ): PointF {
        val (width, height) = stickerSizePx(item, canvasWidth, canvasHeight)
        val local = when (handleType) {
            DELETE_HANDLE -> PointF(-width / 2f, -height / 2f)
            else -> PointF(width / 2f, height / 2f)
        }
        val center = stickerCenterPx(item, canvasWidth, canvasHeight)
        return rotateAndTranslate(local, center.x, center.y, item.transform.rotation)
    }

    fun hitTestHandle(
        x: Float,
        y: Float,
        item: StickerItem,
        canvasWidth: Float,
        canvasHeight: Float,
        handleRadiusPx: Float,
    ): Int? {
        val delete = handleCenter(item, canvasWidth, canvasHeight, DELETE_HANDLE)
        if (distance(x, y, delete.x, delete.y) <= handleRadiusPx) {
            return DELETE_HANDLE
        }
        val transform = handleCenter(item, canvasWidth, canvasHeight, TRANSFORM_HANDLE)
        if (distance(x, y, transform.x, transform.y) <= handleRadiusPx) {
            return TRANSFORM_HANDLE
        }
        return null
    }

    fun touchDistance(centerX: Float, centerY: Float, touchX: Float, touchY: Float): Float {
        val dx = touchX - centerX
        val dy = touchY - centerY
        return sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    }

    fun touchAngleDeg(centerX: Float, centerY: Float, touchX: Float, touchY: Float): Float {
        val dx = touchX - centerX
        val dy = touchY - centerY
        return Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
    }

    /** 相对按下时的距离/角度增量缩放旋转，避免一点就跳变。 */
    fun transformFromHandleDrag(
        item: StickerItem,
        canvasWidth: Float,
        canvasHeight: Float,
        touchX: Float,
        touchY: Float,
        startTouchDistance: Float,
        startTouchAngleDeg: Float,
        startScale: Float,
        startRotationDeg: Float,
        minScale: Float = 0.2f,
        maxScale: Float = 5f,
    ): Pair<Float, Float> {
        val center = stickerCenterPx(item, canvasWidth, canvasHeight)
        val currentDistance = touchDistance(center.x, center.y, touchX, touchY)
        val currentAngle = touchAngleDeg(center.x, center.y, touchX, touchY)
        val scale = (startScale * (currentDistance / startTouchDistance)).coerceIn(minScale, maxScale)
        val rotation = startRotationDeg + (currentAngle - startTouchAngleDeg)
        return scale to rotation
    }

    fun hitTestSticker(
        x: Float,
        y: Float,
        item: StickerItem,
        canvasWidth: Float,
        canvasHeight: Float,
    ): Boolean {
        val center = stickerCenterPx(item, canvasWidth, canvasHeight)
        val (width, height) = stickerSizePx(item, canvasWidth, canvasHeight)
        val localX = x - center.x
        val localY = y - center.y
        val radians = Math.toRadians(-item.transform.rotation.toDouble())
        val cosA = cos(radians).toFloat()
        val sinA = sin(radians).toFloat()
        val unrotatedX = localX * cosA - localY * sinA
        val unrotatedY = localX * sinA + localY * cosA
        return unrotatedX in -width / 2f..width / 2f && unrotatedY in -height / 2f..height / 2f
    }

    fun scaleAndRotationFromHandle(
        item: StickerItem,
        canvasWidth: Float,
        canvasHeight: Float,
        touchX: Float,
        touchY: Float,
        startTouchDistance: Float,
        startTouchAngleDeg: Float,
        startScale: Float,
        startRotationDeg: Float,
        minScale: Float = 0.2f,
        maxScale: Float = 5f,
    ): Pair<Float, Float> = transformFromHandleDrag(
        item, canvasWidth, canvasHeight, touchX, touchY,
        startTouchDistance, startTouchAngleDeg, startScale, startRotationDeg, minScale, maxScale,
    )

    private fun localCorners(width: Float, height: Float): List<PointF> {
        return listOf(
            PointF(-width / 2f, -height / 2f),
            PointF(width / 2f, -height / 2f),
            PointF(width / 2f, height / 2f),
            PointF(-width / 2f, height / 2f),
        )
    }

    private fun rotateAndTranslate(point: PointF, centerX: Float, centerY: Float, rotationDeg: Float): PointF {
        val radians = Math.toRadians(rotationDeg.toDouble())
        val cosA = cos(radians).toFloat()
        val sinA = sin(radians).toFloat()
        return PointF(
            centerX + point.x * cosA - point.y * sinA,
            centerY + point.x * sinA + point.y * cosA,
        )
    }

    private fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x1 - x2
        val dy = y1 - y2
        return sqrt(dx * dx + dy * dy)
    }
}
