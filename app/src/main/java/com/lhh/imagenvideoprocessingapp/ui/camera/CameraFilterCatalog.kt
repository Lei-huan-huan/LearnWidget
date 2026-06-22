package com.lhh.imagenvideoprocessingapp.ui.camera

import com.lhh.imagenvideoprocessingapp.ui.filter.PhotoFilterCatalog
import com.seu.magicfilter.filter.helper.MagicFilterType

/** 相机页滤镜：与照片滤镜页一致的 42 种实时 GPU 滤镜。 */
object CameraFilterCatalog {
    val filters: List<MagicFilterType> = PhotoFilterCatalog.filters
}
