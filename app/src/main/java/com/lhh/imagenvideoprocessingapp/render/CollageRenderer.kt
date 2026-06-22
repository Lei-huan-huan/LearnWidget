package com.lhh.imagenvideoprocessingapp.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import com.lhh.imagenvideoprocessingapp.domain.model.CellTransform
import com.lhh.imagenvideoprocessingapp.domain.model.CollageLayoutTemplate
import kotlin.math.max

object CollageRenderer {

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4285F4")
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }

    fun draw(
        canvas: Canvas,
        layout: CollageLayoutTemplate,
        bitmaps: List<Bitmap?>,
        transforms: List<CellTransform>,
        gapPx: Float,
        backgroundColor: Int,
        selectedCellIndex: Int,
        canvasWidth: Float,
        canvasHeight: Float,
    ) {
        canvas.drawColor(backgroundColor)

        val cellRects = computeCellRects(layout, gapPx, canvasWidth, canvasHeight)
        cellRects.forEachIndexed { index, rect ->
            drawCell(
                canvas = canvas,
                rect = rect,
                bitmap = bitmaps.getOrNull(index),
                transform = transforms.getOrNull(index) ?: CellTransform(),
                isSelected = index == selectedCellIndex,
            )
        }
    }

    fun renderBitmap(
        outputWidth: Int,
        outputHeight: Int,
        layout: CollageLayoutTemplate,
        bitmaps: List<Bitmap?>,
        transforms: List<CellTransform>,
        gapPx: Float,
        backgroundColor: Int,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        draw(
            canvas = canvas,
            layout = layout,
            bitmaps = bitmaps,
            transforms = transforms,
            gapPx = gapPx,
            backgroundColor = backgroundColor,
            selectedCellIndex = -1,
            canvasWidth = outputWidth.toFloat(),
            canvasHeight = outputHeight.toFloat(),
        )
        return bitmap
    }

    fun computeCellRects(
        layout: CollageLayoutTemplate,
        gapPx: Float,
        canvasWidth: Float,
        canvasHeight: Float,
    ): List<RectF> {
        val totalGapX = gapPx * (layout.cols + 1)
        val totalGapY = gapPx * (layout.rows + 1)
        val cellWidth = (canvasWidth - totalGapX) / layout.cols
        val cellHeight = (canvasHeight - totalGapY) / layout.rows

        return buildList {
            for (row in 0 until layout.rows) {
                for (col in 0 until layout.cols) {
                    val left = gapPx + col * (cellWidth + gapPx)
                    val top = gapPx + row * (cellHeight + gapPx)
                    add(RectF(left, top, left + cellWidth, top + cellHeight))
                }
            }
        }
    }

    fun findCellIndexAt(
        layout: CollageLayoutTemplate,
        gapPx: Float,
        canvasWidth: Float,
        canvasHeight: Float,
        x: Float,
        y: Float,
    ): Int {
        val rects = computeCellRects(layout, gapPx, canvasWidth, canvasHeight)
        return rects.indexOfFirst { it.contains(x, y) }
    }

    private fun drawCell(
        canvas: Canvas,
        rect: RectF,
        bitmap: Bitmap?,
        transform: CellTransform,
        isSelected: Boolean,
    ) {
        val checkpoint = canvas.saveLayer(rect, bitmapPaint)
        canvas.clipRect(rect)
        if (bitmap != null) {
            val matrix = buildImageMatrix(bitmap, rect, transform)
            canvas.drawBitmap(bitmap, matrix, bitmapPaint)
        } else {
            val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#EEEEEE")
            }
            canvas.drawRect(rect, placeholderPaint)
        }
        canvas.restoreToCount(checkpoint)

        if (isSelected) {
            canvas.drawRect(rect, borderPaint)
        }
    }

    private fun buildImageMatrix(
        bitmap: Bitmap,
        rect: RectF,
        transform: CellTransform,
    ): Matrix {
        val matrix = Matrix()
        val src = RectF(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat())
        matrix.setRectToRect(src, rect, Matrix.ScaleToFit.CENTER)

        val scale = transform.scale.coerceIn(0.5f, 4f)
        if (scale != 1f) {
            matrix.postScale(scale, scale, rect.centerX(), rect.centerY())
        }
        matrix.postTranslate(transform.offsetX, transform.offsetY)
        return matrix
    }

    fun clampPan(
        bitmap: Bitmap,
        rect: RectF,
        transform: CellTransform,
    ): CellTransform {
        val matrix = buildImageMatrix(bitmap, rect, transform)
        val mapped = RectF(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat())
        matrix.mapRect(mapped)

        val maxOffsetX = max(0f, (mapped.width() - rect.width()) / 2f)
        val maxOffsetY = max(0f, (mapped.height() - rect.height()) / 2f)

        return transform.copy(
            offsetX = transform.offsetX.coerceIn(-maxOffsetX, maxOffsetX),
            offsetY = transform.offsetY.coerceIn(-maxOffsetY, maxOffsetY),
        )
    }
}
