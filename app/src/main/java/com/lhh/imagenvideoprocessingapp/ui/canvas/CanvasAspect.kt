package com.lhh.imagenvideoprocessingapp.ui.canvas

import androidx.annotation.StringRes
import com.lhh.imagenvideoprocessingapp.R

enum class CanvasAspect(
    val widthRatio: Int,
    val heightRatio: Int,
    @StringRes val labelRes: Int,
) {
    SQUARE(1, 1, R.string.canvas_ratio_1_1),
    PORTRAIT_9_16(9, 16, R.string.canvas_ratio_9_16),
    LANDSCAPE_16_9(16, 9, R.string.canvas_ratio_16_9),
    PORTRAIT_3_4(3, 4, R.string.canvas_ratio_3_4),
    LANDSCAPE_4_3(4, 3, R.string.canvas_ratio_4_3),
    ;

    val dimensionRatio: String get() = "$widthRatio:$heightRatio"

    val logicalWidth: Int
        get() {
            val longEdge = LOGICAL_LONG_EDGE
            return if (widthRatio >= heightRatio) {
                longEdge
            } else {
                (longEdge * widthRatio.toFloat() / heightRatio).toInt()
            }
        }

    val logicalHeight: Int
        get() {
            val longEdge = LOGICAL_LONG_EDGE
            return if (heightRatio >= widthRatio) {
                longEdge
            } else {
                (longEdge * heightRatio.toFloat() / widthRatio).toInt()
            }
        }

    companion object {
        private const val LOGICAL_LONG_EDGE = 1920
        val DEFAULT = PORTRAIT_9_16
    }
}
