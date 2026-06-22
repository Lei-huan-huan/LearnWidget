package com.lhh.imagenvideoprocessingapp.ui.sticker

import android.graphics.Bitmap
import android.graphics.Color
import com.lhh.imagenvideoprocessingapp.domain.model.StickerContentRect
import kotlin.math.max
import kotlin.math.min

object StickerBitmapAnalyzer {

    /**
     * 扫描有效像素边界：保留黑色背景，只裁掉透明 / 近白边距。
     */
    fun computeContentRect(bitmap: Bitmap): StickerContentRect {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return StickerContentRect()

        var minX = width
        var minY = height
        var maxX = -1
        var maxY = -1
        val step = max(1, min(width, height) / 320)

        for (y in 0 until height step step) {
            for (x in 0 until width step step) {
                if (isContentPixel(bitmap.getPixel(x, y))) {
                    minX = min(minX, x)
                    minY = min(minY, y)
                    maxX = max(maxX, x)
                    maxY = max(maxY, y)
                }
            }
        }

        if (maxX < minX || maxY < minY) {
            return StickerContentRect()
        }

        // 精细扫描边缘一行/列，避免步进采样漏掉细节
        refineEdge(bitmap, minX, minY, maxX, maxY).let { refined ->
            minX = refined[0]
            minY = refined[1]
            maxX = refined[2]
            maxY = refined[3]
        }

        return StickerContentRect(
            left = minX.toFloat() / width,
            top = minY.toFloat() / height,
            right = (maxX + 1).toFloat() / width,
            bottom = (maxY + 1).toFloat() / height,
        )
    }

    /** 裁掉透明/白边，返回新 bitmap；若无多余边距则返回原图。 */
    fun trimToContent(source: Bitmap): Bitmap {
        val rect = computeContentRect(source)
        if (rect.left <= 0.001f && rect.top <= 0.001f && rect.right >= 0.999f && rect.bottom >= 0.999f) {
            return source
        }
        val left = (rect.left * source.width).toInt().coerceIn(0, source.width - 1)
        val top = (rect.top * source.height).toInt().coerceIn(0, source.height - 1)
        val right = (rect.right * source.width).toInt().coerceIn(left + 1, source.width)
        val bottom = (rect.bottom * source.height).toInt().coerceIn(top + 1, source.height)
        return Bitmap.createBitmap(source, left, top, right - left, bottom - top)
    }

    private fun refineEdge(bitmap: Bitmap, minX: Int, minY: Int, maxX: Int, maxY: Int): IntArray {
        var left = minX
        var top = minY
        var right = maxX
        var bottom = maxY

        while (left > 0 && columnEmpty(bitmap, left - 1, top, bottom)) left--
        while (right < bitmap.width - 1 && columnEmpty(bitmap, right + 1, top, bottom)) right++
        while (top > 0 && rowEmpty(bitmap, top - 1, left, right)) top--
        while (bottom < bitmap.height - 1 && rowEmpty(bitmap, bottom + 1, left, right)) bottom++

        return intArrayOf(left, top, right, bottom)
    }

    private fun columnEmpty(bitmap: Bitmap, x: Int, top: Int, bottom: Int): Boolean {
        for (y in top..bottom) {
            if (isContentPixel(bitmap.getPixel(x, y))) return false
        }
        return true
    }

    private fun rowEmpty(bitmap: Bitmap, y: Int, left: Int, right: Int): Boolean {
        for (x in left..right) {
            if (isContentPixel(bitmap.getPixel(x, y))) return false
        }
        return true
    }

    private fun isContentPixel(color: Int): Boolean {
        val alpha = Color.alpha(color)
        if (alpha < 24) return false
        if (alpha < 230) return true
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        return r < 238 || g < 238 || b < 238
    }
}
