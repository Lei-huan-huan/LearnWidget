package com.lhh.imagenvideoprocessingapp.ui.canvas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Typeface
import kotlin.math.ceil

object TextStickerBitmapFactory {

    private const val TEXT_SIZE_SP = 32f
    private const val PADDING_DP = 12f
    private const val MAX_CHAR_COUNT = 80

    fun create(
        context: Context,
        text: String,
        orientation: TextStickerOrientation,
        textColor: Int = TextStickerColorPalette.defaultColor,
    ): Bitmap? {
        val content = text.trim().take(MAX_CHAR_COUNT)
        if (content.isEmpty()) return null

        val density = context.resources.displayMetrics.density
        val textSizePx = TEXT_SIZE_SP * density
        val padding = (PADDING_DP * density).toInt()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor or 0xFF000000.toInt()
            this.textSize = textSizePx
            typeface = Typeface.DEFAULT_BOLD
        }

        val (width, height, drawBlock) = when (orientation) {
            TextStickerOrientation.HORIZONTAL -> layoutHorizontal(content, paint, padding)
            TextStickerOrientation.VERTICAL -> layoutVertical(content, paint, padding)
        }

        val bitmap = Bitmap.createBitmap(
            width.coerceAtLeast(1),
            height.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888,
        )
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        drawBlock(canvas, paint)
        return bitmap
    }

    private fun layoutHorizontal(
        text: String,
        paint: Paint,
        padding: Int,
    ): Triple<Int, Int, (Canvas, Paint) -> Unit> {
        val metrics = paint.fontMetrics
        val textWidth = paint.measureText(text)
        val textHeight = metrics.descent - metrics.ascent
        val width = ceil(textWidth).toInt() + padding * 2
        val height = ceil(textHeight).toInt() + padding * 2
        val drawBlock: (Canvas, Paint) -> Unit = { canvas, textPaint ->
            canvas.drawText(text, padding.toFloat(), padding - metrics.ascent, textPaint)
        }
        return Triple(width, height, drawBlock)
    }

    private fun layoutVertical(
        text: String,
        paint: Paint,
        padding: Int,
    ): Triple<Int, Int, (Canvas, Paint) -> Unit> {
        val chars = text.toList()
        val metrics = paint.fontMetrics
        val lineHeight = metrics.descent - metrics.ascent
        val maxCharWidth = chars.maxOfOrNull { paint.measureText(it.toString()) } ?: paint.measureText("字")
        val width = ceil(maxCharWidth).toInt() + padding * 2
        val height = ceil(lineHeight * chars.size).toInt() + padding * 2
        val drawBlock: (Canvas, Paint) -> Unit = { canvas, textPaint ->
            var baselineY = padding - metrics.ascent
            val centerX = width / 2f
            for (char in chars) {
                val glyph = char.toString()
                val glyphWidth = textPaint.measureText(glyph)
                canvas.drawText(glyph, centerX - glyphWidth / 2f, baselineY, textPaint)
                baselineY += lineHeight
            }
        }
        return Triple(width, height, drawBlock)
    }
}
