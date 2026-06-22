package com.lhh.imagenvideoprocessingapp.ui.navigation

import android.content.Context
import android.content.Intent
import com.lhh.imagenvideoprocessingapp.ui.camera.CameraActivity
import com.lhh.imagenvideoprocessingapp.ui.collage.CollageActivity
import com.lhh.imagenvideoprocessingapp.ui.export.ExportSuccessActivity
import com.lhh.imagenvideoprocessingapp.ui.filter.FilterActivity
import com.lhh.imagenvideoprocessingapp.ui.sticker.StickerEditorActivity

/** 各功能模块 Activity 的统一跳转入口。 */
object AppNavigator {

    fun collage(context: Context): Intent =
        Intent(context, CollageActivity::class.java)

    fun filter(context: Context): Intent =
        Intent(context, FilterActivity::class.java)

    fun camera(context: Context): Intent =
        Intent(context, CameraActivity::class.java)

    fun stickerEditor(context: Context): Intent =
        Intent(context, StickerEditorActivity::class.java)

    fun exportSuccess(context: Context, exportUri: String): Intent =
        Intent(context, ExportSuccessActivity::class.java)
            .putExtra(ExportSuccessActivity.EXTRA_EXPORT_URI, exportUri)
}
