package com.lhh.imagenvideoprocessingapp.ui.sticker

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.lhh.imagenvideoprocessingapp.domain.model.StickerItem

/**
 * 选中贴纸的控制框与角点手柄（删除 / 缩放旋转），与 OpenGL 层同步绘制。
 */
class StickerHandleOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2563EB")
        style = Paint.Style.STROKE
        strokeWidth = 2f * resources.displayMetrics.density
    }

    private val deleteFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EF4444")
        style = Paint.Style.FILL
    }

    private val transformFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2563EB")
        style = Paint.Style.FILL
    }

    private val handleIconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * resources.displayMetrics.density
        strokeCap = Paint.Cap.ROUND
    }

    private var selectedSticker: StickerItem? = null
    private var canvasWidthPx = 0f
    private var canvasHeightPx = 0f

    fun updateSelection(sticker: StickerItem?, canvasWidth: Float, canvasHeight: Float) {
        selectedSticker = sticker
        canvasWidthPx = canvasWidth
        canvasHeightPx = canvasHeight
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val item = selectedSticker ?: return
        if (canvasWidthPx <= 0f || canvasHeightPx <= 0f) return

        val corners = StickerLayoutEngine.stickerCorners(item, canvasWidthPx, canvasHeightPx)
        val path = Path().apply {
            moveTo(corners[0].x, corners[0].y)
            lineTo(corners[1].x, corners[1].y)
            lineTo(corners[2].x, corners[2].y)
            lineTo(corners[3].x, corners[3].y)
            close()
        }
        canvas.drawPath(path, borderPaint)

        val handleRadius = StickerMath.HANDLE_RADIUS_DP * resources.displayMetrics.density
        drawDeleteHandle(canvas, StickerMath.handleCenter(item, canvasWidthPx, canvasHeightPx, StickerMath.DELETE_HANDLE), handleRadius)
        drawTransformHandle(canvas, StickerMath.handleCenter(item, canvasWidthPx, canvasHeightPx, StickerMath.TRANSFORM_HANDLE), handleRadius)
    }

    private fun drawDeleteHandle(canvas: Canvas, center: PointF, radius: Float) {
        canvas.drawCircle(center.x, center.y, radius, deleteFillPaint)
        val cross = radius * 0.42f
        canvas.drawLine(center.x - cross, center.y - cross, center.x + cross, center.y + cross, handleIconPaint)
        canvas.drawLine(center.x + cross, center.y - cross, center.x - cross, center.y + cross, handleIconPaint)
    }

    private fun drawTransformHandle(canvas: Canvas, center: PointF, radius: Float) {
        canvas.drawCircle(center.x, center.y, radius, transformFillPaint)
        val arcRadius = radius * 0.45f
        val rect = RectF(
            center.x - arcRadius,
            center.y - arcRadius,
            center.x + arcRadius,
            center.y + arcRadius,
        )
        canvas.drawArc(rect, 30f, 240f, false, handleIconPaint)
        val arrowAngle = Math.toRadians(250.0)
        val arrowX = center.x + arcRadius * kotlin.math.cos(arrowAngle).toFloat()
        val arrowY = center.y + arcRadius * kotlin.math.sin(arrowAngle).toFloat()
        canvas.drawLine(arrowX, arrowY, arrowX + radius * 0.18f, arrowY - radius * 0.12f, handleIconPaint)
    }
}
