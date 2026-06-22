package com.lhh.imagenvideoprocessingapp.ui.canvas

import androidx.annotation.StringRes
import com.lhh.imagenvideoprocessingapp.R

data class TextStickerColorOption(
    val color: Int,
    @StringRes val labelRes: Int,
)

object TextStickerColorPalette {
    val defaultColor: Int = 0xFF0F172A.toInt()

    val options: List<TextStickerColorOption> = listOf(
        TextStickerColorOption(0xFF0F172A.toInt(), R.string.canvas_text_color_black),
        TextStickerColorOption(0xFFFFFFFF.toInt(), R.string.canvas_text_color_white),
        TextStickerColorOption(0xFF64748B.toInt(), R.string.canvas_text_color_gray),
        TextStickerColorOption(0xFFEF4444.toInt(), R.string.canvas_text_color_red),
        TextStickerColorOption(0xFFF59E0B.toInt(), R.string.canvas_text_color_orange),
        TextStickerColorOption(0xFFEAB308.toInt(), R.string.canvas_text_color_yellow),
        TextStickerColorOption(0xFF10B981.toInt(), R.string.canvas_text_color_green),
        TextStickerColorOption(0xFF2563EB.toInt(), R.string.canvas_text_color_blue),
        TextStickerColorOption(0xFF8B5CF6.toInt(), R.string.canvas_text_color_purple),
        TextStickerColorOption(0xFFEC4899.toInt(), R.string.canvas_text_color_pink),
    )
}
