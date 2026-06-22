package com.lhh.imagenvideoprocessingapp.ui.canvas

import androidx.annotation.StringRes
import com.lhh.imagenvideoprocessingapp.R
import kotlin.math.roundToInt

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

    /** 编辑器布局用的逻辑坐标（长边 1920）。 */
    val logicalWidth: Int
        get() {
            val longEdge = LOGICAL_LONG_EDGE
            return if (widthRatio >= heightRatio) {
                longEdge
            } else {
                (longEdge * widthRatio.toFloat() / heightRatio).roundToInt()
            }
        }

    val logicalHeight: Int
        get() {
            val longEdge = LOGICAL_LONG_EDGE
            return if (heightRatio >= widthRatio) {
                longEdge
            } else {
                (longEdge * heightRatio.toFloat() / widthRatio).roundToInt()
            }
        }

    /** 导出宽度：竖版短边 1080，横版长边 1920，正方形固定 1080。 */
    val exportWidth: Int
        get() = when {
            widthRatio == heightRatio -> EXPORT_SHORT_EDGE
            widthRatio > heightRatio -> EXPORT_LONG_EDGE
            else -> (EXPORT_LONG_EDGE * widthRatio.toFloat() / heightRatio).roundToInt()
        }

    /** 导出高度：竖版长边 1920，横版短边 1080，正方形固定 1080。 */
    val exportHeight: Int
        get() = when {
            widthRatio == heightRatio -> EXPORT_SHORT_EDGE
            heightRatio > widthRatio -> EXPORT_LONG_EDGE
            else -> (EXPORT_LONG_EDGE * heightRatio.toFloat() / widthRatio).roundToInt()
        }

    /**
     * 按目标长边缩放导出尺寸；正方形始终 1080×1080。
     * @param longEdge 竖版/横版的长边像素，默认 1920（1080p）。
     */
    fun scaledExportSize(longEdge: Int = EXPORT_LONG_EDGE): Pair<Int, Int> {
        if (widthRatio == heightRatio) {
            return EXPORT_SHORT_EDGE to EXPORT_SHORT_EDGE
        }
        val scale = longEdge.toFloat() / EXPORT_LONG_EDGE
        return (exportWidth * scale).roundToInt() to (exportHeight * scale).roundToInt()
    }

    companion object {
        private const val LOGICAL_LONG_EDGE = 1920
        const val EXPORT_LONG_EDGE = 1920
        const val EXPORT_SHORT_EDGE = 1080
        const val EXPORT_LONG_EDGE_HD = 2048
        val DEFAULT = PORTRAIT_9_16
    }
}
