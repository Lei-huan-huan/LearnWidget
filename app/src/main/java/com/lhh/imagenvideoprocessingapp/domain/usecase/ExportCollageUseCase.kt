package com.lhh.imagenvideoprocessingapp.domain.usecase

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.lhh.imagenvideoprocessingapp.domain.model.CellTransform
import com.lhh.imagenvideoprocessingapp.domain.model.CollageLayoutTemplate
import com.lhh.imagenvideoprocessingapp.render.CollageRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

class ExportCollageUseCase(private val context: Context) {

    suspend fun render(
        layout: CollageLayoutTemplate,
        bitmaps: List<Bitmap?>,
        transforms: List<CellTransform>,
        gapPx: Float,
        backgroundColor: Int,
        outputWidth: Int = 2048,
        outputHeight: Int = outputWidth,
    ): Bitmap = withContext(Dispatchers.IO) {
        CollageRenderer.renderBitmap(
            outputWidth = outputWidth,
            outputHeight = outputHeight,
            layout = layout,
            bitmaps = bitmaps,
            transforms = transforms,
            gapPx = gapPx * (outputWidth / 1080f),
            backgroundColor = backgroundColor,
        )
    }

    suspend operator fun invoke(
        layout: CollageLayoutTemplate,
        bitmaps: List<Bitmap?>,
        transforms: List<CellTransform>,
        gapPx: Float,
        backgroundColor: Int,
        outputWidth: Int = 2048,
        outputHeight: Int = outputWidth,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val rendered = render(
                layout = layout,
                bitmaps = bitmaps,
                transforms = transforms,
                gapPx = gapPx,
                backgroundColor = backgroundColor,
                outputWidth = outputWidth,
                outputHeight = outputHeight,
            )
            try {
                saveToGallery(rendered)
            } finally {
                rendered.recycle()
            }
        }
    }

    suspend fun saveToGallery(bitmap: Bitmap): Uri = withContext(Dispatchers.IO) {
        saveToGalleryInternal(bitmap)
    }

    @Throws(IOException::class)
    private fun saveToGalleryInternal(bitmap: Bitmap): Uri {
        val fileName = "collage_${System.currentTimeMillis()}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ImageCollage")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("无法创建 MediaStore 条目")

        resolver.openOutputStream(uri)?.use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 92, output)) {
                throw IOException("JPEG 压缩失败")
            }
        } ?: throw IOException("无法打开输出流")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        return uri
    }
}
