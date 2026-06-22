package com.lhh.imagenvideoprocessingapp.ui.canvas

import androidx.annotation.StringRes
import com.lhh.imagenvideoprocessingapp.R

data class CanvasBackgroundOption(
    val color: Int,
    @StringRes val labelRes: Int,
)

object CanvasBackgroundPalette {
    val options: List<CanvasBackgroundOption> = listOf(
        CanvasBackgroundOption(0xFFFFFFFF.toInt(), R.string.canvas_bg_white),
        CanvasBackgroundOption(0xFFF1F5F9.toInt(), R.string.canvas_bg_light_gray),
        CanvasBackgroundOption(0xFFE2E8F0.toInt(), R.string.canvas_bg_gray),
        CanvasBackgroundOption(0xFF000000.toInt(), R.string.canvas_bg_black),
        CanvasBackgroundOption(0xFFDBEAFE.toInt(), R.string.canvas_bg_blue),
        CanvasBackgroundOption(0xFFFEF3C7.toInt(), R.string.canvas_bg_cream),
        CanvasBackgroundOption(0xFFFCE7F3.toInt(), R.string.canvas_bg_pink),
        CanvasBackgroundOption(0xFFD1FAE5.toInt(), R.string.canvas_bg_mint),
    )

    fun opaque(color: Int): Int = color or 0xFF000000.toInt()
}
