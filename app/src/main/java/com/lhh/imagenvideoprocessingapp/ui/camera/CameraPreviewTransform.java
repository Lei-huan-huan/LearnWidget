package com.lhh.imagenvideoprocessingapp.ui.camera;

import android.graphics.SurfaceTexture;
import android.opengl.Matrix;

/**
 * CameraX + SurfaceTexture 预览变换：getTransformMatrix + CENTER_CROP（矩阵内裁切，不碰 adjustSize 旋转）。
 */
final class CameraPreviewTransform {

    private CameraPreviewTransform() {
    }

    static void build(float[] out, SurfaceTexture surfaceTexture,
                      int viewWidth, int viewHeight,
                      int displayBufferWidth, int displayBufferHeight) {
        // 相机传感器 → 纹理坐标系；再叠加 center-crop 以填满 View。
        surfaceTexture.getTransformMatrix(out);
        applyCenterCrop(out, viewWidth, viewHeight, displayBufferWidth, displayBufferHeight);
    }

    /**
     * 计算 center-crop 缩放比：视图比缓冲更宽时裁上下，更高时裁左右。
     * 录像编码器与预览共用此比例，保证成片与屏幕一致。
     */
    static float[] centerCropScales(int viewWidth, int viewHeight,
                                    int displayBufferWidth, int displayBufferHeight) {
        float scaleX = 1f;
        float scaleY = 1f;
        if (viewWidth <= 0 || viewHeight <= 0 || displayBufferWidth <= 0 || displayBufferHeight <= 0) {
            return new float[]{scaleX, scaleY};
        }
        float viewAspect = (float) viewWidth / viewHeight;
        float bufferAspect = (float) displayBufferWidth / displayBufferHeight;
        if (viewAspect > bufferAspect) {
            scaleY = bufferAspect / viewAspect;
        } else {
            scaleX = viewAspect / bufferAspect;
        }
        return new float[]{scaleX, scaleY};
    }

    private static void applyCenterCrop(float[] matrix, int viewWidth, int viewHeight,
                                        int displayBufferWidth, int displayBufferHeight) {
        float[] scales = centerCropScales(viewWidth, viewHeight, displayBufferWidth, displayBufferHeight);
        float scaleX = scales[0];
        float scaleY = scales[1];
        float translateX = (1f - scaleX) / 2f;
        float translateY = (1f - scaleY) / 2f;
        Matrix.translateM(matrix, 0, translateX, translateY, 0f);
        Matrix.scaleM(matrix, 0, scaleX, scaleY, 1f);
    }
}
