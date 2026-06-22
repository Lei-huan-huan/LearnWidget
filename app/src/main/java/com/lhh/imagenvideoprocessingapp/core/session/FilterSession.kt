package com.lhh.imagenvideoprocessingapp.core.session

import android.net.Uri

/** 跨页面传递待滤镜处理的单张图片 URI（拼图/画布 → 滤镜页）。 */
object FilterSession {
    var pendingUri: Uri? = null
}
