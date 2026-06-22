package com.lhh.imagenvideoprocessingapp.ui.camera

import android.content.Context
import android.graphics.Bitmap
import com.seu.magicfilter.filter.helper.MagicFilterType
import com.seu.magicfilter.utils.MagicBitmapFilter

/**
 * 相机拍照后的离线 GPU 滤镜应用（与预览使用同一套 MagicFilterType）。
 */
object CameraFilterApplier {

    /**
     * 若 [filter] 不是 [MagicFilterType.NONE]，对 [source] 应用 GPU 滤镜。
     *
     * @return 滤镜结果 Bitmap；无需滤镜时返回 null，调用方应保留原图。
     */
    fun applyIfNeeded(
        context: Context,
        source: Bitmap,
        filter: MagicFilterType,
    ): Bitmap? {
        if (filter == MagicFilterType.NONE) {
            return null
        }
        return MagicBitmapFilter.apply(context.applicationContext, source, filter)
    }
}
