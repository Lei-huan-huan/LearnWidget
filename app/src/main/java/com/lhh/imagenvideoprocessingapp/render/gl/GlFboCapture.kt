package com.lhh.imagenvideoprocessingapp.render.gl

import android.graphics.Bitmap
import android.opengl.GLES20
import java.nio.IntBuffer

/**
 * 离屏 FBO 渲染并读回 Bitmap，供贴纸导出复用。
 */
object GlFboCapture {

    fun renderToBitmap(
        outWidth: Int,
        outHeight: Int,
        restoreViewportWidth: Int,
        restoreViewportHeight: Int,
        draw: (width: Int, height: Int) -> Unit,
    ): Bitmap {
        val outW = outWidth.coerceAtLeast(1)
        val outH = outHeight.coerceAtLeast(1)

        val frameBuffer = IntArray(1)
        val texture = IntArray(1)
        val renderBuffer = IntArray(1)

        GLES20.glGenFramebuffers(1, frameBuffer, 0)
        GLES20.glGenTextures(1, texture, 0)
        GLES20.glGenRenderbuffers(1, renderBuffer, 0)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture[0])
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA,
            outW, outH, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null,
        )
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, frameBuffer[0])
        GLES20.glFramebufferTexture2D(
            GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0,
            GLES20.GL_TEXTURE_2D, texture[0], 0,
        )
        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, renderBuffer[0])
        GLES20.glRenderbufferStorage(GLES20.GL_RENDERBUFFER, GLES20.GL_DEPTH_COMPONENT16, outW, outH)
        GLES20.glFramebufferRenderbuffer(
            GLES20.GL_FRAMEBUFFER, GLES20.GL_DEPTH_ATTACHMENT,
            GLES20.GL_RENDERBUFFER, renderBuffer[0],
        )

        GLES20.glViewport(0, 0, outW, outH)
        draw(outW, outH)

        val buffer = IntArray(outW * outH)
        val intBuffer = IntBuffer.wrap(buffer)
        intBuffer.position(0)
        GLES20.glReadPixels(0, 0, outW, outH, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, intBuffer)

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glDeleteFramebuffers(1, frameBuffer, 0)
        GLES20.glDeleteTextures(1, texture, 0)
        GLES20.glDeleteRenderbuffers(1, renderBuffer, 0)
        GLES20.glViewport(0, 0, restoreViewportWidth, restoreViewportHeight)

        return rgbaToArgbBitmap(buffer, outW, outH)
    }

    private fun rgbaToArgbBitmap(buffer: IntArray, width: Int, height: Int): Bitmap {
        val pixels = IntArray(width * height)
        var offset = 0
        for (y in 0 until height) {
            for (x in 0 until width) {
                val color = buffer[(height - y - 1) * width + x]
                pixels[offset++] = color and 0xFF00FF00.toInt() or
                    (color shl 16 and 0x00FF0000) or
                    (color shr 16 and 0x000000FF)
            }
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }
}
