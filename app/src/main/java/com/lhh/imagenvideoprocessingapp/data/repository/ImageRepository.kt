package com.lhh.imagenvideoprocessingapp.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.lhh.imagenvideoprocessingapp.native.NativeDecodedImage
import com.lhh.imagenvideoprocessingapp.native.NativeImageEngine
import java.io.ByteArrayInputStream
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ImageRepository(private val context: Context) {

    suspend fun decodePreview(uri: Uri, maxSize: Int = 1080): Bitmap? = withContext(Dispatchers.IO) {
        when (uri.scheme) {
            "file" -> uri.path?.let { decodeFile(it, maxSize) }
            else -> decodeFromContentUri(uri, maxSize)
        }
    }

    /**
     * Content URI 无法直接 mmap：JPEG 落盘走 turbojpeg 缩放解码，其余走内存 BitmapFactory。
     */
    private fun decodeFromContentUri(uri: Uri, maxSize: Int): Bitmap? {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return null
        if (bytes.isEmpty()) return null

        if (isJpeg(bytes)) {
            val tempFile = File(context.cacheDir, "decode_${UUID.randomUUID()}.jpg")
            return try {
                tempFile.writeBytes(bytes)
                decodeFile(tempFile.absolutePath, maxSize)
            } finally {
                tempFile.delete()
            }
        }
        return decodeBytes(bytes, maxSize)
    }

    /** 本地路径：JPEG 优先 native turbojpeg（支持缩放），失败回退 BitmapFactory。 */
    private fun decodeFile(path: String, maxSize: Int): Bitmap? {
        val orientation = readExifOrientation(path)
        val decoded = decodeBitmapRaw(path, maxSize) ?: return null
        return applyExifOrientation(decoded, orientation)
    }

    private fun decodeBitmapRaw(path: String, maxSize: Int): Bitmap? {
        if (path.endsWith(".jpg", ignoreCase = true) ||
            path.endsWith(".jpeg", ignoreCase = true)
        ) {
            NativeImageEngine.decodeJpegFile(path, maxSize, maxSize)?.toBitmap()?.let { return it }
        }
        return decodeWithBitmapFactory(path, maxSize)
    }

    private fun decodeBytes(bytes: ByteArray, maxSize: Int): Bitmap? {
        val orientation = readExifOrientation(bytes)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSize)
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
        return applyExifOrientation(decoded, orientation)
    }

    private fun isJpeg(bytes: ByteArray): Boolean {
        return bytes.size >= 2 &&
            bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte()
    }

    private fun NativeDecodedImage.toBitmap(): Bitmap {
        val pixels = IntArray(width * height)
        var src = 0
        for (i in pixels.indices) {
            val r = rgba[src++].toInt() and 0xFF
            val g = rgba[src++].toInt() and 0xFF
            val b = rgba[src++].toInt() and 0xFF
            val a = rgba[src++].toInt() and 0xFF
            pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun decodeWithBitmapFactory(path: String, maxSize: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSize)
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(path, options)
    }

    private fun readExifOrientation(path: String): Int {
        return runCatching {
            ExifInterface(path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun readExifOrientation(bytes: ByteArray): Int {
        return runCatching {
            ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    /**
     * turbojpeg / BitmapFactory 解码的是传感器原始像素，需按 EXIF 旋正。
     * 手机竖拍大图通常带 ORIENTATION_ROTATE_90，不处理会横着显示。
     */
    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        if (orientation == ExifInterface.ORIENTATION_NORMAL ||
            orientation == ExifInterface.ORIENTATION_UNDEFINED
        ) {
            return bitmap
        }

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }

        val oriented = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (oriented !== bitmap && !bitmap.isRecycled) {
            bitmap.recycle()
        }
        return oriented
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxSize: Int): Int {
        var inSampleSize = 1
        if (width > maxSize || height > maxSize) {
            var halfWidth = width / 2
            var halfHeight = height / 2
            while (halfWidth / inSampleSize >= maxSize && halfHeight / inSampleSize >= maxSize) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
