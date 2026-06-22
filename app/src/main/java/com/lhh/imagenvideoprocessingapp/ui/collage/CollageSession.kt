package com.lhh.imagenvideoprocessingapp.ui.collage

import android.net.Uri

/** Fragment 间传递待拼图图片 URI */
object CollageSession {
    var pendingUris: List<Uri> = emptyList()
}
