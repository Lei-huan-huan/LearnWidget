package com.lhh.imagenvideoprocessingapp.ui.sticker

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLSurfaceView
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.ViewConfiguration
import com.lhh.imagenvideoprocessingapp.domain.model.StickerScene
import com.lhh.imagenvideoprocessingapp.domain.model.StickerTransform
import com.lhh.imagenvideoprocessingapp.render.gl.StickerGlRenderer
import kotlin.math.hypot

@SuppressLint("ViewConstructor")
class StickerGlSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : GLSurfaceView(context, attrs) {

    interface Listener {
        fun onStickerSelected(id: String?)
        fun onStickerTransformChanged(id: String, transform: StickerTransform)
        fun onStickerDeleted(id: String)
        fun onSceneChanged()
    }

    var stickerListener: Listener? = null

    private val renderer = StickerGlRenderer(context)
    private var handleRadiusPx = 0f
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    @Volatile
    var currentScene: StickerScene = StickerScene()
        private set

    private var activeStickerId: String? = null
    private var activeHandle: Int? = null
    private var lastTouchX = 0f
    private var lastTouchY = 0f

    private var handleDownX = 0f
    private var handleDownY = 0f
    private var handleDragActive = false
    private var handleStartTouchDistance = 1f
    private var handleStartTouchAngleDeg = 0f
    private var handleStartScale = 1f
    private var handleStartRotationDeg = 0f

    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
            val id = currentScene.selectedId ?: return false
            if (currentScene.stickers.none { it.id == id }) return false
            activeStickerId = id
            activeHandle = null
            renderMode = RENDERMODE_CONTINUOUSLY
            return true
        }

        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val id = activeStickerId ?: return false
            val sticker = currentScene.stickers.find { it.id == id } ?: return false
            val newScale = (sticker.transform.scale * detector.scaleFactor).coerceIn(0.2f, 5f)
            val newTransform = sticker.transform.copy(scale = newScale)
            applyLocalTransform(id, newTransform)
            stickerListener?.onStickerTransformChanged(id, newTransform)
            stickerListener?.onSceneChanged()
            return true
        }
    })

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        holder.setFormat(android.graphics.PixelFormat.TRANSLUCENT)
        setRenderer(renderer)
        renderMode = RENDERMODE_WHEN_DIRTY
        preserveEGLContextOnPause = true
        handleRadiusPx = StickerMath.HANDLE_RADIUS_DP * resources.displayMetrics.density
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            queueEvent {
                renderer.setViewSize(w, h)
            }
            requestRender()
        }
    }

    fun setScene(scene: StickerScene) {
        currentScene = scene
        queueEvent {
            renderer.setScene(scene)
            requestRender()
        }
    }

    fun requestCapture(maxLongEdge: Int = 2048, callback: (Bitmap) -> Unit) {
        val viewW = width.coerceAtLeast(1)
        val viewH = height.coerceAtLeast(1)
        queueEvent {
            renderer.captureBitmap(viewW, viewH, maxLongEdge) { bitmap ->
                post { callback(bitmap) }
            }
        }
    }

    fun requestCaptureExact(outWidth: Int, outHeight: Int, callback: (Bitmap) -> Unit) {
        queueEvent {
            renderer.captureBitmapExact(outWidth, outHeight) { bitmap ->
                post { callback(bitmap) }
            }
        }
    }

    fun releaseGlResources() {
        queueEvent { renderer.release() }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        if (scaleDetector.isInProgress) {
            if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                activeStickerId = null
                renderMode = RENDERMODE_WHEN_DIRTY
                requestRender()
            }
            return true
        }

        val scene = currentScene
        if (scene.stickers.isEmpty()) return super.onTouchEvent(event)

        val canvasW = width.toFloat().coerceAtLeast(1f)
        val canvasH = height.toFloat().coerceAtLeast(1f)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
                handleDragActive = false
                val selected = scene.selectedId?.let { id -> scene.stickers.find { it.id == id } }
                if (selected != null) {
                    val handle = StickerMath.hitTestHandle(
                        event.x, event.y, selected, canvasW, canvasH, handleRadiusPx,
                    )
                    if (handle == StickerMath.DELETE_HANDLE) {
                        stickerListener?.onStickerDeleted(selected.id)
                        return true
                    }
                    if (handle == StickerMath.TRANSFORM_HANDLE) {
                        activeStickerId = selected.id
                        activeHandle = StickerMath.TRANSFORM_HANDLE
                        handleDownX = event.x
                        handleDownY = event.y
                        val center = StickerMath.stickerCenterPx(selected, canvasW, canvasH)
                        handleStartTouchDistance = StickerMath.touchDistance(center.x, center.y, event.x, event.y)
                        handleStartTouchAngleDeg = StickerMath.touchAngleDeg(center.x, center.y, event.x, event.y)
                        handleStartScale = selected.transform.scale
                        handleStartRotationDeg = selected.transform.rotation
                        renderMode = RENDERMODE_CONTINUOUSLY
                        return true
                    }
                }

                val hit = scene.stickers
                    .sortedByDescending { it.zIndex }
                    .firstOrNull { StickerMath.hitTestSticker(event.x, event.y, it, canvasW, canvasH) }

                if (hit != null) {
                    activeStickerId = hit.id
                    activeHandle = null
                    stickerListener?.onStickerSelected(hit.id)
                    renderMode = RENDERMODE_CONTINUOUSLY
                } else {
                    activeStickerId = null
                    activeHandle = null
                    stickerListener?.onStickerSelected(null)
                    requestRender()
                }
            }

            MotionEvent.ACTION_MOVE -> {
                val id = activeStickerId ?: return true
                val sticker = currentScene.stickers.find { it.id == id } ?: return true
                val newTransform = when (activeHandle) {
                    StickerMath.TRANSFORM_HANDLE -> {
                        if (!handleDragActive) {
                            if (hypot(event.x - handleDownX, event.y - handleDownY) < touchSlop) {
                                return true
                            }
                            handleDragActive = true
                        }
                        val (scale, rotation) = StickerMath.transformFromHandleDrag(
                            sticker,
                            canvasW,
                            canvasH,
                            event.x,
                            event.y,
                            handleStartTouchDistance,
                            handleStartTouchAngleDeg,
                            handleStartScale,
                            handleStartRotationDeg,
                        )
                        sticker.transform.copy(scale = scale, rotation = rotation)
                    }

                    else -> {
                        val dx = (event.x - lastTouchX) / canvasW
                        val dy = (event.y - lastTouchY) / canvasH
                        lastTouchX = event.x
                        lastTouchY = event.y
                        sticker.transform.copy(
                            centerX = (sticker.transform.centerX + dx).coerceIn(0f, 1f),
                            centerY = (sticker.transform.centerY + dy).coerceIn(0f, 1f),
                        )
                    }
                }
                applyLocalTransform(id, newTransform)
                stickerListener?.onStickerTransformChanged(id, newTransform)
                stickerListener?.onSceneChanged()
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                activeStickerId = null
                activeHandle = null
                handleDragActive = false
                renderMode = RENDERMODE_WHEN_DIRTY
                requestRender()
            }
        }
        return true
    }

    private fun applyLocalTransform(id: String, transform: StickerTransform) {
        currentScene = currentScene.copy(
            stickers = currentScene.stickers.map { item ->
                if (item.id == id) item.copy(transform = transform) else item
            },
        )
        queueEvent {
            renderer.setScene(currentScene)
        }
    }
}
