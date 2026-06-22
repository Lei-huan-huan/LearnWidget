package com.seu.magicfilter.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.opengl.GLES20;
import android.util.Log;

import com.seu.magicfilter.encoder.gles.EglCore;
import com.seu.magicfilter.encoder.gles.OffscreenSurface;
import com.seu.magicfilter.filter.base.gpuimage.GPUImageFilter;
import com.seu.magicfilter.filter.helper.MagicFilterFactory;
import com.seu.magicfilter.filter.helper.MagicFilterType;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

public final class MagicBitmapFilter {

    private static final String TAG = "MagicBitmapFilter";
    private static final Object LOCK = new Object();

    private MagicBitmapFilter() {
    }

    /**
     * Applies a GPU filter to a bitmap offscreen.
     * Must be called from a background thread; internally synchronized for GL safety.
     */
    public static Bitmap apply(Context context, Bitmap source, MagicFilterType type) {
        if (source == null || source.isRecycled()) {
            return null;
        }
        if (type == null || type == MagicFilterType.NONE) {
            return null;
        }

        synchronized (LOCK) {
            MagicParams.context = context.getApplicationContext();
            int width = source.getWidth();
            int height = source.getHeight();

            EglCore eglCore = new EglCore(null, 0);
            OffscreenSurface surface = new OffscreenSurface(eglCore, width, height);
            surface.makeCurrent();

            int inputTexture = OpenGlUtils.NO_TEXTURE;
            GPUImageFilter filter = null;
            try {
                filter = MagicFilterFactory.initFilters(type);
                if (filter == null) {
                    throw new IllegalStateException("Unsupported filter: " + type);
                }

                filter.init();
                filter.onInputSizeChanged(width, height);
                filter.onDisplaySizeChanged(width, height);

                inputTexture = OpenGlUtils.loadTexture(source, OpenGlUtils.NO_TEXTURE, false);

                FloatBuffer cubeBuffer = createFloatBuffer(TextureRotationUtil.CUBE);
                // Static bitmap: use standard texture coords (not camera flipVertical).
                FloatBuffer texBuffer = createFloatBuffer(TextureRotationUtil.TEXTURE_NO_ROTATION);

                drawToSurface(filter, inputTexture, cubeBuffer, texBuffer, width, height);
                // Second pass ensures lookup / overlay textures loaded via runOnDraw are applied.
                drawToSurface(filter, inputTexture, cubeBuffer, texBuffer, width, height);

                return readPixelsToBitmap(width, height);
            } catch (RuntimeException e) {
                Log.e(TAG, "Filter failed: " + type, e);
                throw e;
            } finally {
                if (inputTexture != OpenGlUtils.NO_TEXTURE) {
                    GLES20.glDeleteTextures(1, new int[]{inputTexture}, 0);
                }
                if (filter != null) {
                    filter.destroy();
                }
                GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
                surface.releaseEglSurface();
                eglCore.release();
            }
        }
    }

    private static void drawToSurface(
            GPUImageFilter filter,
            int inputTexture,
            FloatBuffer cubeBuffer,
            FloatBuffer texBuffer,
            int width,
            int height) {
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        GLES20.glViewport(0, 0, width, height);
        GLES20.glClearColor(0f, 0f, 0f, 1f);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
        filter.onDrawFrame(inputTexture, cubeBuffer, texBuffer);
    }

    private static FloatBuffer createFloatBuffer(float[] data) {
        FloatBuffer buffer = ByteBuffer.allocateDirect(data.length * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer();
        buffer.put(data).position(0);
        return buffer;
    }

    private static Bitmap readPixelsToBitmap(int width, int height) {
        IntBuffer buffer = IntBuffer.allocate(width * height);
        GLES20.glReadPixels(0, 0, width, height, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buffer);
        int[] pixels = buffer.array();
        flipVerticalInPlace(pixels, width, height);
        Bitmap result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        result.copyPixelsFromBuffer(IntBuffer.wrap(pixels));
        return result;
    }

    private static void flipVerticalInPlace(int[] pixels, int width, int height) {
        for (int y = 0; y < height / 2; y++) {
            int topRow = y * width;
            int bottomRow = (height - 1 - y) * width;
            for (int x = 0; x < width; x++) {
                int topIndex = topRow + x;
                int bottomIndex = bottomRow + x;
                int temp = pixels[topIndex];
                pixels[topIndex] = pixels[bottomIndex];
                pixels[bottomIndex] = temp;
            }
        }
    }

    private static Bitmap copyBitmap(Bitmap source) {
        return source.copy(Bitmap.Config.ARGB_8888, true);
    }
}
