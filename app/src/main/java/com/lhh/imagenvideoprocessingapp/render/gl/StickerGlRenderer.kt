package com.lhh.imagenvideoprocessingapp.render.gl

import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import com.lhh.imagenvideoprocessingapp.domain.model.StickerContentRect
import com.lhh.imagenvideoprocessingapp.domain.model.StickerItem
import com.lhh.imagenvideoprocessingapp.domain.model.StickerScene
import com.lhh.imagenvideoprocessingapp.ui.sticker.StickerLayoutEngine
import java.nio.FloatBuffer
import java.nio.IntBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * GLES2 多贴纸合成渲染器：纹理四边形 + MVP 变换，支持 FBO 离屏导出。
 */
class StickerGlRenderer(
    private val context: Context,
) : GLSurfaceView.Renderer {

    data class GpuSticker(
        val id: String,
        val textureId: Int,
        val bitmapWidth: Int,
        val bitmapHeight: Int,
        val contentRect: StickerContentRect,
        val texCoordBuffer: FloatBuffer,
        val centerX: Float,
        val centerY: Float,
        val scale: Float,
        val rotation: Float,
        val flipHorizontal: Boolean,
        val flipVertical: Boolean,
        val zIndex: Int,
    )

    private var program = 0
    private var positionHandle = 0
    private var texCoordHandle = 0
    private var mvpHandle = 0
    private var textureHandle = 0
    private var alphaHandle = 0

    private var viewWidth = 1
    private var viewHeight = 1

    @Volatile
    private var scene: StickerScene = StickerScene()

    private val gpuStickers = LinkedHashMap<String, GpuSticker>()
    private data class TextureEntry(
        val textureId: Int,
        val revision: Int,
    )

    private val textureCache = LinkedHashMap<String, TextureEntry>()

    var onSurfaceReady: (() -> Unit)? = null

    fun setScene(newScene: StickerScene) {
        scene = newScene
    }

    fun getScene(): StickerScene = scene

    override fun onSurfaceCreated(unused: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        val vertexShader = GlUtil.loadShaderAsset(context, "shaders/sticker_vertex.glsl", GLES20.GL_VERTEX_SHADER)
        val fragmentShader = GlUtil.loadShaderAsset(context, "shaders/sticker_fragment.glsl", GLES20.GL_FRAGMENT_SHADER)
        program = GlUtil.linkProgram(vertexShader, fragmentShader)
        GLES20.glDeleteShader(vertexShader)
        GLES20.glDeleteShader(fragmentShader)

        positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
        texCoordHandle = GLES20.glGetAttribLocation(program, "aTexCoord")
        mvpHandle = GLES20.glGetUniformLocation(program, "uMVPMatrix")
        textureHandle = GLES20.glGetUniformLocation(program, "uTexture")
        alphaHandle = GLES20.glGetUniformLocation(program, "uAlpha")

        syncTextures(scene.stickers)
        onSurfaceReady?.invoke()
    }

    fun setViewSize(width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
    }

    override fun onSurfaceChanged(unused: GL10?, width: Int, height: Int) {
        setViewSize(width, height)
    }

    override fun onDrawFrame(unused: GL10?) {
        syncTextures(scene.stickers)
        drawScene(viewWidth, viewHeight, scene)
    }

    fun captureBitmap(viewWidth: Int, viewHeight: Int, maxLongEdge: Int, callback: (Bitmap) -> Unit) {
        val vw = viewWidth.coerceAtLeast(1)
        val vh = viewHeight.coerceAtLeast(1)
        val maxEdge = maxLongEdge.coerceIn(512, 4096)
        val outW: Int
        val outH: Int
        if (vw >= vh) {
            outW = maxEdge
            outH = (maxEdge * vh / vw).coerceAtLeast(1)
        } else {
            outH = maxEdge
            outW = (maxEdge * vw / vh).coerceAtLeast(1)
        }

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
        drawScene(outW, outH, scene)

        val buffer = IntArray(outW * outH)
        val intBuffer = IntBuffer.wrap(buffer)
        intBuffer.position(0)
        GLES20.glReadPixels(0, 0, outW, outH, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, intBuffer)

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glDeleteFramebuffers(1, frameBuffer, 0)
        GLES20.glDeleteTextures(1, texture, 0)
        GLES20.glDeleteRenderbuffers(1, renderBuffer, 0)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)

        val pixels = IntArray(outW * outH)
        var offset = 0
        for (y in 0 until outH) {
            for (x in 0 until outW) {
                val color = buffer[(outH - y - 1) * outW + x]
                pixels[offset++] = color and 0xFF00FF00.toInt() or
                    (color shl 16 and 0x00FF0000) or
                    (color shr 16 and 0x000000FF)
            }
        }
        callback(Bitmap.createBitmap(pixels, outW, outH, Bitmap.Config.ARGB_8888))
    }

    /** 按固定逻辑尺寸导出（9:16 画布所见即所得）。 */
    fun captureBitmapExact(outWidth: Int, outHeight: Int, callback: (Bitmap) -> Unit) {
        val outW = outWidth.coerceIn(512, 4096)
        val outH = outHeight.coerceIn(512, 4096)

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
        drawScene(outW, outH, scene)

        val buffer = IntArray(outW * outH)
        val intBuffer = IntBuffer.wrap(buffer)
        intBuffer.position(0)
        GLES20.glReadPixels(0, 0, outW, outH, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, intBuffer)

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glDeleteFramebuffers(1, frameBuffer, 0)
        GLES20.glDeleteTextures(1, texture, 0)
        GLES20.glDeleteRenderbuffers(1, renderBuffer, 0)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)

        val pixels = IntArray(outW * outH)
        var offset = 0
        for (y in 0 until outH) {
            for (x in 0 until outW) {
                val color = buffer[(outH - y - 1) * outW + x]
                pixels[offset++] = color and 0xFF00FF00.toInt() or
                    (color shl 16 and 0x00FF0000) or
                    (color shr 16 and 0x000000FF)
            }
        }
        callback(Bitmap.createBitmap(pixels, outW, outH, Bitmap.Config.ARGB_8888))
    }

    private fun drawScene(width: Int, height: Int, drawScene: StickerScene) {
        val bg = drawScene.backgroundColor
        GLES20.glClearColor(
            android.graphics.Color.red(bg) / 255f,
            android.graphics.Color.green(bg) / 255f,
            android.graphics.Color.blue(bg) / 255f,
            android.graphics.Color.alpha(bg) / 255f,
        )
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val sorted = drawScene.stickers.sortedBy { it.zIndex }
        for (item in sorted) {
            val gpu = gpuStickers[item.id] ?: continue
            drawSticker(width.toFloat(), height.toFloat(), gpu)
        }
    }

    private fun drawSticker(viewW: Float, viewH: Float, sticker: GpuSticker) {
        val (baseWidth, baseHeight) = StickerLayoutEngine.stickerSizePx(
            bitmapWidth = sticker.bitmapWidth,
            bitmapHeight = sticker.bitmapHeight,
            scale = sticker.scale,
            canvasWidth = viewW,
        )

        val mvp = GlUtil.buildStickerMvpMatrix(
            viewWidth = viewW,
            viewHeight = viewH,
            centerX = sticker.centerX * viewW,
            centerY = sticker.centerY * viewH,
            stickerWidth = baseWidth,
            stickerHeight = baseHeight,
            rotationDeg = sticker.rotation,
            flipHorizontal = sticker.flipHorizontal,
            flipVertical = sticker.flipVertical,
        )

        GLES20.glUseProgram(program)
        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvp, 0)
        GLES20.glUniform1f(alphaHandle, 1f)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, sticker.textureId)
        GLES20.glUniform1i(textureHandle, 0)

        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 0, GlUtil.quadVertexBuffer)

        GLES20.glEnableVertexAttribArray(texCoordHandle)
        GLES20.glVertexAttribPointer(texCoordHandle, 2, GLES20.GL_FLOAT, false, 0, sticker.texCoordBuffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDisableVertexAttribArray(positionHandle)
        GLES20.glDisableVertexAttribArray(texCoordHandle)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
    }

    private fun syncTextures(stickers: List<StickerItem>) {
        val activeIds = stickers.map { it.id }.toSet()
        val removeIds = textureCache.keys.filter { it !in activeIds }
        for (id in removeIds) {
            GlUtil.deleteTexture(textureCache.remove(id)?.textureId ?: 0)
            gpuStickers.remove(id)
        }

        for (item in stickers) {
            val cached = textureCache[item.id]
            val textureId = if (cached != null && cached.revision == item.textureRevision) {
                cached.textureId
            } else {
                if (cached != null) {
                    GlUtil.deleteTexture(cached.textureId)
                }
                val uploaded = GlUtil.uploadTexture(item.bitmap)
                textureCache[item.id] = TextureEntry(uploaded, item.textureRevision)
                uploaded
            }
            val previous = gpuStickers[item.id]
            val texCoords = if (
                previous != null &&
                previous.contentRect == item.contentRect &&
                cached?.revision == item.textureRevision
            ) {
                previous.texCoordBuffer
            } else {
                GlUtil.texCoordBufferForContent(item.contentRect)
            }
            gpuStickers[item.id] = GpuSticker(
                id = item.id,
                textureId = textureId,
                bitmapWidth = item.bitmap.width,
                bitmapHeight = item.bitmap.height,
                contentRect = item.contentRect,
                texCoordBuffer = texCoords,
                centerX = item.transform.centerX,
                centerY = item.transform.centerY,
                scale = item.transform.scale,
                rotation = item.transform.rotation,
                flipHorizontal = item.transform.flipHorizontal,
                flipVertical = item.transform.flipVertical,
                zIndex = item.zIndex,
            )
        }
    }

    fun release() {
        for (entry in textureCache.values) {
            GlUtil.deleteTexture(entry.textureId)
        }
        textureCache.clear()
        gpuStickers.clear()
        if (program != 0) {
            GLES20.glDeleteProgram(program)
            program = 0
        }
    }
}
