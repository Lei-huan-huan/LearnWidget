package com.lhh.imagenvideoprocessingapp.domain.usecase

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

enum class ExportImageFormat {
    JPEG,
    PNG,
}

class ExportStickerUseCase(private val context: Context) {

    suspend fun saveBitmap(bitmap: Bitmap): Result<Uri> =
        saveBitmap(bitmap, ExportImageFormat.JPEG)

    suspend fun saveBitmap(bitmap: Bitmap, format: ExportImageFormat): Result<Uri> =
        withContext(Dispatchers.IO) {
            runCatching {
                try {
                    saveToGallery(bitmap, format)
                } finally {
                    bitmap.recycle()
                }
            }
        }

    /**
     * 将 Bitmap 写回已有 MediaStore URI（用于相机拍照后覆盖原图）。
     * 调用方负责在写入完成后 recycle [bitmap]。
     */
    suspend fun saveBitmapToUri(
        bitmap: Bitmap,
        uri: Uri,
        format: ExportImageFormat,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val compressFormat = when (format) {
                ExportImageFormat.JPEG -> Bitmap.CompressFormat.JPEG
                ExportImageFormat.PNG -> Bitmap.CompressFormat.PNG
            }
            val quality = when (format) {
                ExportImageFormat.JPEG -> 92
                ExportImageFormat.PNG -> 100
            }
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                check(bitmap.compress(compressFormat, quality, stream)) {
                    "Failed to compress bitmap"
                }
            } ?: throw IOException("Failed to open output stream for $uri")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                context.contentResolver.update(uri, values, null, null)
            }
        }
    }

    @Throws(IOException::class)
    private fun saveToGallery(bitmap: Bitmap, format: ExportImageFormat): Uri {
        val extension = when (format) {
            ExportImageFormat.JPEG -> "jpg"
            ExportImageFormat.PNG -> "png"
        }
        val mimeType = when (format) {
            ExportImageFormat.JPEG -> "image/jpeg"
            ExportImageFormat.PNG -> "image/png"
        }
        val compressFormat = when (format) {
            ExportImageFormat.JPEG -> Bitmap.CompressFormat.JPEG
            ExportImageFormat.PNG -> Bitmap.CompressFormat.PNG
        }
        val quality = when (format) {
            ExportImageFormat.JPEG -> 92
            ExportImageFormat.PNG -> 100
        }

        val fileName = "sticker_${System.currentTimeMillis()}.$extension"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ImageCollage")
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("Failed to create MediaStore entry")
        resolver.openOutputStream(uri)?.use { stream ->
            if (!bitmap.compress(compressFormat, quality, stream)) {
                throw IOException("Failed to compress bitmap")
            }
        } ?: throw IOException("Failed to open output stream")
        return uri
    }
}
