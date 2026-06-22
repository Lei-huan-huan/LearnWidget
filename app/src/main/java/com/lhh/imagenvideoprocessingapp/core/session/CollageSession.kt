package com.lhh.imagenvideoprocessingapp.core.session

import android.net.Uri

/** 跨页面传递待拼图图片 URI（相机、自动化测试 → 拼图页）。 */
object CollageSession {
    var pendingUris: List<Uri> = emptyList()
}
