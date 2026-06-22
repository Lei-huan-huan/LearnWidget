package com.lhh.imagenvideoprocessingapp.ui.sticker

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import com.lhh.imagenvideoprocessingapp.domain.model.StickerFilter
import kotlin.math.min
import kotlin.math.sqrt

object StickerImageOps {

    /** 根据四角采样背景色，将相近像素设为透明。 */
    fun removeBackground(source: Bitmap, threshold: Int = 38): Bitmap {
        val width = source.width
        val height = source.height
        val output = source.copy(Bitmap.Config.ARGB_8888, true)
        val bg = averageCornerColor(source)
        val pixels = IntArray(width * height)
        output.getPixels(pixels, 0, width, 0, 0, width, height)
        for (i in pixels.indices) {
            if (colorDistance(pixels[i], bg) <= threshold) {
                pixels[i] = Color.TRANSPARENT
            }
        }
        output.setPixels(pixels, 0, width, 0, 0, width, height)
        return output
    }

    fun addBorder(source: Bitmap, borderPx: Int = 8, borderColor: Int = Color.WHITE): Bitmap {
        val stroke = borderPx.coerceAtLeast(2)
        val output = Bitmap.createBitmap(
            source.width + stroke * 2,
            source.height + stroke * 2,
            Bitmap.Config.ARGB_8888,
        )
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            this.strokeWidth = stroke.toFloat()
        }
        canvas.drawRect(
            stroke / 2f,
            stroke / 2f,
            output.width - stroke / 2f,
            output.height - stroke / 2f,
            paint,
        )
        canvas.drawBitmap(source, stroke.toFloat(), stroke.toFloat(), null)
        return output
    }

    /** 中心正方形裁剪，保留主体区域。 */
    fun centerSquareCrop(source: Bitmap): Bitmap {
        val size = min(source.width, source.height)
        val left = (source.width - size) / 2
        val top = (source.height - size) / 2
        return Bitmap.createBitmap(source, left, top, size, size)
    }

    fun applyFilter(source: Bitmap, filter: StickerFilter): Bitmap {
        if (filter == StickerFilter.NONE) return source.copy(Bitmap.Config.ARGB_8888, true)
        val output = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(filterMatrix(filter))
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return output
    }

    fun nextFilter(current: StickerFilter): StickerFilter {
        val values = StickerFilter.entries
        val index = values.indexOf(current)
        return values[(index + 1) % values.size]
    }

    fun filterLabel(filter: StickerFilter): String = when (filter) {
        StickerFilter.NONE -> "原图"
        StickerFilter.GRAYSCALE -> "黑白"
        StickerFilter.WARM -> "暖色"
        StickerFilter.COOL -> "冷色"
        StickerFilter.VINTAGE -> "复古"
    }

    private fun filterMatrix(filter: StickerFilter): ColorMatrix = when (filter) {
        StickerFilter.GRAYSCALE -> ColorMatrix().apply { setSaturation(0f) }
        StickerFilter.WARM -> ColorMatrix(
            floatArrayOf(
                1.12f, 0f, 0f, 0f, 12f,
                0f, 1.04f, 0f, 0f, 6f,
                0f, 0f, 0.92f, 0f, -6f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        StickerFilter.COOL -> ColorMatrix(
            floatArrayOf(
                0.92f, 0f, 0f, 0f, -4f,
                0f, 1.02f, 0f, 0f, 2f,
                0f, 0f, 1.12f, 0f, 10f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        StickerFilter.VINTAGE -> ColorMatrix(
            floatArrayOf(
                0.9f, 0.3f, 0.1f, 0f, 20f,
                0.2f, 0.8f, 0.1f, 0f, 10f,
                0.1f, 0.2f, 0.7f, 0f, 5f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        StickerFilter.NONE -> ColorMatrix()
    }

    private fun averageCornerColor(bitmap: Bitmap): Int {
        val samples = listOf(
            bitmap.getPixel(0, 0),
            bitmap.getPixel(bitmap.width - 1, 0),
            bitmap.getPixel(0, bitmap.height - 1),
            bitmap.getPixel(bitmap.width - 1, bitmap.height - 1),
        )
        var r = 0
        var g = 0
        var b = 0
        samples.forEach { color ->
            r += Color.red(color)
            g += Color.green(color)
            b += Color.blue(color)
        }
        return Color.rgb(r / samples.size, g / samples.size, b / samples.size)
    }

    private fun colorDistance(c1: Int, c2: Int): Int {
        val dr = Color.red(c1) - Color.red(c2)
        val dg = Color.green(c1) - Color.green(c2)
        val db = Color.blue(c1) - Color.blue(c2)
        return sqrt((dr * dr + dg * dg + db * db).toDouble()).toInt()
    }

    fun recycleIfDifferent(old: Bitmap?, new: Bitmap) {
        if (old != null && old !== new && !old.isRecycled) {
            old.recycle()
        }
    }
}
