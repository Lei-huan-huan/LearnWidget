package com.lhh.imagenvideoprocessingapp.core.session

import android.net.Uri

/** 跨页面传递待编辑贴纸图片 URI。 */
object StickerSession {
    var pendingUris: List<Uri> = emptyList()
}
