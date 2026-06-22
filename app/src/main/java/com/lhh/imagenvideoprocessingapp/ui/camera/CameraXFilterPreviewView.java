package com.lhh.imagenvideoprocessingapp.ui.camera;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.SurfaceTexture;
import android.opengl.EGL14;
import android.opengl.GLES20;
import android.util.AttributeSet;
import android.view.Surface;

import androidx.camera.core.SurfaceRequest;

import com.seu.magicfilter.encoder.video.TextureMovieEncoder;
import com.seu.magicfilter.filter.base.MagicCameraInputFilter;
import com.seu.magicfilter.filter.helper.MagicFilterType;
import com.seu.magicfilter.helper.SavePictureTask;
import com.seu.magicfilter.utils.OpenGlUtils;
import com.seu.magicfilter.utils.Rotation;
import com.seu.magicfilter.utils.TextureRotationUtil;
import com.seu.magicfilter.widget.base.MagicBaseView;

import java.io.File;
import java.nio.IntBuffer;
import java.util.concurrent.Executor;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * CameraX 实时 GPU 滤镜预览；拍照/录像直接采集当前帧，所见即所得。
 */
public class CameraXFilterPreviewView extends MagicBaseView {

    private static final int RECORDING_OFF = 0;
    private static final int RECORDING_ON = 1;
    private static final int RECORDING_RESUMED = 2;

    public interface OnPreviewSurfaceReadyListener {
        void onPreviewSurfaceReady(Surface surface);
    }

    public interface OnVideoRecordListener {
        void onVideoRecordingFinished(File outputFile);
    }

    public interface OnPhotoCaptureListener {
        void onPhotoCaptured(Bitmap bitmap);

        void onPhotoCaptureFailed();
    }

    public interface PreviewTransformationListener {
        void onTransformationInfo(int rotationDegrees);
    }

    private MagicCameraInputFilter cameraInputFilter;
    private SurfaceTexture surfaceTexture;
    private Surface previewSurface;
    private OnPreviewSurfaceReadyListener previewSurfaceListener;
    private OnVideoRecordListener videoRecordListener;

    private final TextureMovieEncoder videoEncoder = new TextureMovieEncoder();
    private boolean recordingEnabled;
    private int recordingStatus = RECORDING_OFF;
    private File recordingOutputFile;

    private volatile boolean previewReady = false;
    private volatile boolean awaitingCameraFrame = false;
    private volatile boolean capturePhotoRequested = false;
    private OnPhotoCaptureListener photoCaptureListener;

    private int bufferWidth;
    private int bufferHeight;
    private int displayBufferWidth;
    private int displayBufferHeight;
    private final float[] textureTransform = new float[16];

    public CameraXFilterPreviewView(Context context) {
        this(context, null);
    }

    public CameraXFilterPreviewView(Context context, AttributeSet attrs) {
        super(context, attrs);
        scaleType = ScaleType.FIT_XY;
    }

    public void setOnPreviewSurfaceReadyListener(OnPreviewSurfaceReadyListener listener) {
        previewSurfaceListener = listener;
        if (previewSurface != null && listener != null) {
            post(() -> listener.onPreviewSurfaceReady(previewSurface));
        }
    }

    public void setOnVideoRecordListener(OnVideoRecordListener listener) {
        videoRecordListener = listener;
    }

    public void setRecordingOutputFile(File file) {
        recordingOutputFile = file;
    }

    public Surface getPreviewSurface() {
        return previewSurface;
    }

    public void setPreviewReady(boolean ready) {
        previewReady = ready;
        if (!ready) {
            requestRender();
        }
    }

    /** 切换前后摄时短暂等待新帧，避免旧画面卡住或闪一帧错误方向。 */
    public void prepareForCameraSwitch() {
        awaitingCameraFrame = true;
        requestRender();
    }

    /**
     * CameraX 每次请求输入 Surface 时调用（含切换摄像头）。
     * 每次创建新的 SurfaceTexture + Surface，旧的在相机释放后回收。
     */
    public void handleCameraSurfaceRequest(
            SurfaceRequest request,
            Executor executor,
            PreviewTransformationListener listener
    ) {
        final int width = request.getResolution().getWidth();
        final int height = request.getResolution().getHeight();
        queueEvent(() -> {
            final SurfaceTexture previousTexture = surfaceTexture;
            final Surface previousSurface = previewSurface;

            if (previousTexture != null) {
                previousTexture.setOnFrameAvailableListener(null);
                try {
                    previousTexture.detachFromGLContext();
                } catch (Exception ignored) {
                    // 旧纹理可能已 detach
                }
            }

            surfaceTexture = new SurfaceTexture(textureId);
            surfaceTexture.setDefaultBufferSize(width, height);
            surfaceTexture.setOnFrameAvailableListener(st -> {
                if (st != surfaceTexture) {
                    return;
                }
                if (awaitingCameraFrame) {
                    awaitingCameraFrame = false;
                }
                requestRender();
            });
            previewSurface = new Surface(surfaceTexture);

            bufferWidth = width;
            bufferHeight = height;
            imageWidth = width;
            imageHeight = height;
            if (cameraInputFilter != null) {
                cameraInputFilter.onInputSizeChanged(imageWidth, imageHeight);
            }
            resetTextureBuffers();
            onFilterChanged();
            awaitingCameraFrame = true;
            previewReady = true;

            post(() -> {
                request.setTransformationInfoListener(executor, info -> {
                    if (listener != null) {
                        listener.onTransformationInfo(info.getRotationDegrees());
                    }
                });
                request.provideSurface(
                        previewSurface,
                        executor,
                        result -> releasePreviousCameraInput(previousSurface, previousTexture)
                );
            });
        });
        requestRender();
    }

    private void releasePreviousCameraInput(Surface previousSurface, SurfaceTexture previousTexture) {
        queueEvent(() -> {
            if (previousSurface != null && previousSurface != previewSurface) {
                previousSurface.release();
            }
            if (previousTexture != null && previousTexture != surfaceTexture) {
                previousTexture.release();
            }
        });
    }

    /** 截取当前屏幕已渲染帧（含滤镜），与预览完全一致。 */
    public void capturePhoto(OnPhotoCaptureListener listener) {
        photoCaptureListener = listener;
        capturePhotoRequested = true;
        requestRender();
    }

    public void updatePreviewLayout(int previewWidth, int previewHeight, int rotationDegrees) {
        bufferWidth = previewWidth;
        bufferHeight = previewHeight;
        if (rotationDegrees == 90 || rotationDegrees == 270) {
            displayBufferWidth = previewHeight;
            displayBufferHeight = previewWidth;
        } else {
            displayBufferWidth = previewWidth;
            displayBufferHeight = previewHeight;
        }
        queueEvent(() -> {
            imageWidth = previewWidth;
            imageHeight = previewHeight;
            if (surfaceTexture != null) {
                surfaceTexture.setDefaultBufferSize(previewWidth, previewHeight);
            }
            if (cameraInputFilter != null) {
                cameraInputFilter.onInputSizeChanged(imageWidth, imageHeight);
            }
            resetTextureBuffers();
            onFilterChanged();
            previewReady = true;
        });
        requestRender();
    }

    public void changeRecordingState(boolean enabled) {
        recordingEnabled = enabled;
        requestRender();
    }

    @Override
    public void setFilter(final MagicFilterType type) {
        super.setFilter(type);
        videoEncoder.setFilter(type);
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        super.onSurfaceChanged(gl, width, height);
        queueEvent(this::onFilterChanged);
    }

    private void resetTextureBuffers() {
        gLCubeBuffer.clear();
        gLCubeBuffer.put(TextureRotationUtil.CUBE).position(0);
        gLTextureBuffer.clear();
        // 与 MagicCameraView / GPUImageFilter 一致：配合 getTransformMatrix 做 Y 轴翻转。
        gLTextureBuffer.put(TextureRotationUtil.getRotation(Rotation.NORMAL, false, true)).position(0);
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        super.onSurfaceCreated(gl, config);
        if (cameraInputFilter == null) {
            cameraInputFilter = new MagicCameraInputFilter();
            cameraInputFilter.init();
        }
        if (textureId == OpenGlUtils.NO_TEXTURE) {
            textureId = OpenGlUtils.getExternalOESTextureID();
        }
        if (previewSurfaceListener != null) {
            post(() -> previewSurfaceListener.onPreviewSurfaceReady(previewSurface));
        }
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        super.onDrawFrame(gl);
        if (!previewReady || surfaceTexture == null || cameraInputFilter == null) {
            return;
        }
        // 切换摄像头后等待首帧，期间清黑屏避免显示上一路相机的残留画面。
        if (awaitingCameraFrame) {
            GLES20.glClearColor(0f, 0f, 0f, 1f);
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
            return;
        }
        surfaceTexture.updateTexImage();
        handleRecordingStateMachine();

        // OES 纹理 → 滤镜链 → 屏幕；录像/拍照均采集此管线输出。
        CameraPreviewTransform.build(
                textureTransform,
                surfaceTexture,
                surfaceWidth,
                surfaceHeight,
                displayBufferWidth,
                displayBufferHeight
        );
        cameraInputFilter.setTextureTransformMatrix(textureTransform);

        int drawTextureId = textureId;
        if (filter == null) {
            cameraInputFilter.onDrawFrame(textureId, gLCubeBuffer, gLTextureBuffer);
        } else {
            drawTextureId = cameraInputFilter.onDrawToTexture(textureId);
            if (drawTextureId != OpenGlUtils.NO_TEXTURE) {
                filter.onDrawFrame(drawTextureId, gLCubeBuffer, gLTextureBuffer);
            }
        }

        if (recordingEnabled && recordingStatus == RECORDING_ON) {
            videoEncoder.setTextureId(drawTextureId);
            videoEncoder.frameAvailable(surfaceTexture);
        }

        if (capturePhotoRequested) {
            capturePhotoRequested = false;
            deliverCapturedPhoto(readCurrentFrameBitmap());
        }
    }

    /**
     * 录像状态机：OFF → ON（首帧启动编码器）→ RESUMED（EGL 上下文重建后恢复）。
     * 停止录像时延迟回调，等待编码器刷完尾帧。
     */
    private void handleRecordingStateMachine() {
        if (recordingEnabled) {
            switch (recordingStatus) {
                case RECORDING_OFF:
                    if (recordingOutputFile != null && surfaceWidth > 0 && surfaceHeight > 0) {
                        float[] crop = CameraPreviewTransform.centerCropScales(
                                surfaceWidth, surfaceHeight, displayBufferWidth, displayBufferHeight);
                        videoEncoder.setCenterCropScale(crop[0], crop[1]);
                        videoEncoder.setPreviewSize(imageWidth, imageHeight);
                        videoEncoder.setTextureBuffer(gLTextureBuffer);
                        videoEncoder.setCubeBuffer(gLCubeBuffer);
                        videoEncoder.startRecording(new TextureMovieEncoder.EncoderConfig(
                                recordingOutputFile,
                                surfaceWidth,
                                surfaceHeight,
                                4_000_000,
                                EGL14.eglGetCurrentContext(),
                                null
                        ));
                        recordingStatus = RECORDING_ON;
                    }
                    break;
                case RECORDING_RESUMED:
                    videoEncoder.updateSharedContext(EGL14.eglGetCurrentContext());
                    recordingStatus = RECORDING_ON;
                    break;
                case RECORDING_ON:
                    break;
                default:
                    throw new RuntimeException("unknown recording status " + recordingStatus);
            }
        } else {
            switch (recordingStatus) {
                case RECORDING_ON:
                case RECORDING_RESUMED:
                    videoEncoder.stopRecording();
                    recordingStatus = RECORDING_OFF;
                    if (videoRecordListener != null && recordingOutputFile != null) {
                        File finished = recordingOutputFile;
                        postDelayed(() -> videoRecordListener.onVideoRecordingFinished(finished), 600L);
                    }
                    break;
                case RECORDING_OFF:
                    break;
                default:
                    throw new RuntimeException("unknown recording status " + recordingStatus);
            }
        }
    }

    private Bitmap readCurrentFrameBitmap() {
        if (surfaceWidth <= 0 || surfaceHeight <= 0) {
            return null;
        }
        IntBuffer buffer = IntBuffer.allocate(surfaceWidth * surfaceHeight);
        GLES20.glReadPixels(0, 0, surfaceWidth, surfaceHeight, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buffer);
        int[] pixels = buffer.array();
        flipVerticalInPlace(pixels, surfaceWidth, surfaceHeight);
        Bitmap result = Bitmap.createBitmap(surfaceWidth, surfaceHeight, Bitmap.Config.ARGB_8888);
        result.copyPixelsFromBuffer(IntBuffer.wrap(pixels));
        return result;
    }

    private void flipVerticalInPlace(int[] pixels, int width, int height) {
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

    private void deliverCapturedPhoto(Bitmap bitmap) {
        OnPhotoCaptureListener listener = photoCaptureListener;
        photoCaptureListener = null;
        if (listener == null) {
            if (bitmap != null && !bitmap.isRecycled()) {
                bitmap.recycle();
            }
            return;
        }
        post(() -> {
            if (bitmap != null) {
                listener.onPhotoCaptured(bitmap);
            } else {
                listener.onPhotoCaptureFailed();
            }
        });
    }

    @Override
    protected void onFilterChanged() {
        super.onFilterChanged();
        if (cameraInputFilter != null) {
            cameraInputFilter.onDisplaySizeChanged(surfaceWidth, surfaceHeight);
            if (filter != null && imageWidth > 0 && imageHeight > 0) {
                cameraInputFilter.initCameraFrameBuffer(imageWidth, imageHeight);
            } else {
                cameraInputFilter.destroyFramebuffers();
            }
        }
    }

    @Override
    public void savePicture(SavePictureTask savePictureTask) {
    }

    public void releasePreviewSurface() {
        if (recordingEnabled) {
            changeRecordingState(false);
        }
        previewReady = false;
        queueEvent(() -> {
            if (cameraInputFilter != null) {
                cameraInputFilter.destroy();
                cameraInputFilter = null;
            }
            if (previewSurface != null) {
                previewSurface.release();
                previewSurface = null;
            }
            if (surfaceTexture != null) {
                surfaceTexture.release();
                surfaceTexture = null;
            }
            deleteTextures();
        });
    }
}
