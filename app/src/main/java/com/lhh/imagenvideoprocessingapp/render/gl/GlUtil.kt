package com.lhh.imagenvideoprocessingapp.render.gl

import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import android.util.Log
import com.lhh.imagenvideoprocessingapp.domain.model.StickerContentRect
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

object GlUtil {

    private const val TAG = "GlUtil"

    private val QUAD_VERTICES = floatArrayOf(
        -0.5f, -0.5f, 0f,
        0.5f, -0.5f, 0f,
        -0.5f, 0.5f, 0f,
        0.5f, 0.5f, 0f,
    )

    private val QUAD_TEX_COORDS = floatArrayOf(
        0f, 1f,
        1f, 1f,
        0f, 0f,
        1f, 0f,
    )

    fun createFloatBuffer(data: FloatArray): FloatBuffer {
        return ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(data)
            .apply { position(0) }
    }

    val quadVertexBuffer: FloatBuffer = createFloatBuffer(QUAD_VERTICES)
    val quadTexCoordBuffer: FloatBuffer = createFloatBuffer(QUAD_TEX_COORDS)

    fun texCoordBufferForContent(rect: StickerContentRect): FloatBuffer {
        val coords = floatArrayOf(
            rect.left, 1f - rect.bottom,
            rect.right, 1f - rect.bottom,
            rect.left, 1f - rect.top,
            rect.right, 1f - rect.top,
        )
        return createFloatBuffer(coords)
    }

    fun loadShaderAsset(context: Context, assetPath: String, type: Int): Int {
        val source = context.assets.open(assetPath).bufferedReader().use(BufferedReader::readText)
        return compileShader(type, source)
    }

    fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw RuntimeException("Shader compile failed: $log")
        }
        return shader
    }

    fun linkProgram(vertexShader: Int, fragmentShader: Int): Int {
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vertexShader)
        GLES20.glAttachShader(program, fragmentShader)
        GLES20.glLinkProgram(program)
        val linked = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linked, 0)
        if (linked[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(program)
            GLES20.glDeleteProgram(program)
            throw RuntimeException("Program link failed: $log")
        }
        return program
    }

    fun uploadTexture(bitmap: Bitmap): Int {
        val textureIds = IntArray(1)
        GLES20.glGenTextures(1, textureIds, 0)
        val textureId = textureIds[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        return textureId
    }

    fun deleteTexture(textureId: Int) {
        if (textureId != 0) {
            GLES20.glDeleteTextures(1, intArrayOf(textureId), 0)
        }
    }

    fun buildStickerMvpMatrix(
        viewWidth: Float,
        viewHeight: Float,
        centerX: Float,
        centerY: Float,
        stickerWidth: Float,
        stickerHeight: Float,
        rotationDeg: Float,
        flipHorizontal: Boolean,
        flipVertical: Boolean,
    ): FloatArray {
        val projection = FloatArray(16)
        val view = FloatArray(16)
        val model = FloatArray(16)
        val mvp = FloatArray(16)
        val temp = FloatArray(16)

        Matrix.orthoM(projection, 0, 0f, viewWidth, viewHeight, 0f, -1f, 1f)
        Matrix.setIdentityM(view, 0)

        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, centerX, centerY, 0f)
        Matrix.rotateM(model, 0, rotationDeg, 0f, 0f, 1f)
        val scaleX = stickerWidth * if (flipHorizontal) -1f else 1f
        val scaleY = stickerHeight * if (flipVertical) -1f else 1f
        Matrix.scaleM(model, 0, scaleX, scaleY, 1f)

        Matrix.multiplyMM(temp, 0, view, 0, model, 0)
        Matrix.multiplyMM(mvp, 0, projection, 0, temp, 0)
        return mvp
    }

    fun checkGlError(label: String) {
        var error = GLES20.glGetError()
        while (error != GLES20.GL_NO_ERROR) {
            Log.e(TAG, "$label: glError 0x${Integer.toHexString(error)}")
            error = GLES20.glGetError()
        }
    }
}
