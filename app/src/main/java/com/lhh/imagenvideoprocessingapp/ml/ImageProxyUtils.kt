package com.lhh.imagenvideoprocessingapp.ml

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage
import androidx.camera.core.ImageProxy
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

internal fun ImageProxy.toBitmap(): Bitmap {
    return if (planes.size == 1 && planes[0].pixelStride == 4) {
        toRgbaBitmap()
    } else {
        yuvToBitmap()
    }
}

private fun ImageProxy.toRgbaBitmap(): Bitmap {
    val plane = planes[0]
    val buffer = plane.buffer.duplicate().apply { rewind() }
    val rowStride = plane.rowStride
    val fullBitmap = if (rowStride == width * 4) {
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            it.copyPixelsFromBuffer(buffer)
        }
    } else {
        createBitmapFromRgbaRows(buffer, width, height, rowStride)
    }

    val crop = cropRect
    return if (crop.left == 0 && crop.top == 0 && crop.width() == width && crop.height() == height) {
        fullBitmap
    } else {
        Bitmap.createBitmap(fullBitmap, crop.left, crop.top, crop.width(), crop.height()).also {
            if (fullBitmap != it) {
                fullBitmap.recycle()
            }
        }
    }
}

private fun createBitmapFromRgbaRows(
    buffer: ByteBuffer,
    width: Int,
    height: Int,
    rowStride: Int,
): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val rowBytes = ByteArray(width * 4)
    val pixels = IntArray(width)
    for (y in 0 until height) {
        buffer.position(y * rowStride)
        buffer.get(rowBytes, 0, width * 4)
        for (x in 0 until width) {
            val index = x * 4
            val r = rowBytes[index].toInt() and 0xFF
            val g = rowBytes[index + 1].toInt() and 0xFF
            val b = rowBytes[index + 2].toInt() and 0xFF
            val a = rowBytes[index + 3].toInt() and 0xFF
            pixels[x] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        bitmap.setPixels(pixels, 0, width, 0, y, width, 1)
    }
    return bitmap
}

private fun ImageProxy.yuvToBitmap(): Bitmap {
    val crop = cropRect
    val nv21 = yuv420888ToNv21(this)
    val yuvImage = YuvImage(nv21, ImageFormat.NV21, width, height, null)
    val output = ByteArrayOutputStream()
    yuvImage.compressToJpeg(crop, 90, output)
    val jpegBytes = output.toByteArray()
    return BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
        ?: throw IllegalStateException("Failed to decode camera frame")
}

private fun yuv420888ToNv21(image: ImageProxy): ByteArray {
    val yPlane = image.planes[0]
    val uPlane = image.planes[1]
    val vPlane = image.planes[2]

    val yBuffer = yPlane.buffer.duplicate().apply { rewind() }
    val uBuffer = uPlane.buffer.duplicate().apply { rewind() }
    val vBuffer = vPlane.buffer.duplicate().apply { rewind() }

    val ySize = yBuffer.remaining()
    val nv21 = ByteArray(ySize + ySize / 2)

    yBuffer.get(nv21, 0, ySize)

    val pixelStride = uPlane.pixelStride
    val rowStride = uPlane.rowStride
    if (pixelStride == 1 && rowStride == image.width / 2) {
        uBuffer.get(nv21, ySize, uBuffer.remaining())
        vBuffer.get(nv21, ySize + uBuffer.remaining(), vBuffer.remaining())
        return nv21
    }

    var offset = ySize
    for (row in 0 until image.height / 2) {
        for (col in 0 until image.width / 2) {
            val vuIndex = col * pixelStride + row * rowStride
            nv21[offset++] = vBuffer.get(vuIndex)
            nv21[offset++] = uBuffer.get(vuIndex)
        }
    }
    return nv21
}
