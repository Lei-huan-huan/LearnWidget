package com.lhh.imagenvideoprocessingapp.ui.collage

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import com.lhh.imagenvideoprocessingapp.domain.model.CellTransform
import com.lhh.imagenvideoprocessingapp.domain.model.CollageRenderData
import com.lhh.imagenvideoprocessingapp.render.CollageRenderer

class CollageEditorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    interface Listener {
        fun onCellSelected(index: Int)
        fun onCellTransformChanged(index: Int, transform: CellTransform)
        fun onCellDoubleTap(index: Int) {}
    }

    var listener: Listener? = null

    private var renderData: CollageRenderData? = null

    private val scaleDetector = ScaleGestureDetector(context, ScaleListener())
    private val gestureDetector = GestureDetector(context, GestureListener())

    private var activeCellIndex = -1
    private var lastFocusX = 0f
    private var lastFocusY = 0f

    init {
        isFocusable = true
        isFocusableInTouchMode = true
    }

    fun setRenderData(data: CollageRenderData) {
        renderData = data
        activeCellIndex = data.selectedCellIndex
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val data = renderData ?: return
        CollageRenderer.draw(
            canvas = canvas,
            layout = data.layout,
            bitmaps = data.bitmaps,
            transforms = data.transforms,
            gapPx = data.gapPx,
            backgroundColor = data.backgroundColor,
            selectedCellIndex = data.selectedCellIndex,
            canvasWidth = width.toFloat(),
            canvasHeight = height.toFloat(),
        )
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val data = renderData ?: return super.onTouchEvent(event)

        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastFocusX = event.x
                lastFocusY = event.y
                val index = CollageRenderer.findCellIndexAt(
                    layout = data.layout,
                    gapPx = data.gapPx,
                    canvasWidth = width.toFloat(),
                    canvasHeight = height.toFloat(),
                    x = event.x,
                    y = event.y,
                )
                if (index >= 0) {
                    activeCellIndex = index
                    listener?.onCellSelected(index)
                }
            }

            MotionEvent.ACTION_MOVE -> {
                if (event.pointerCount == 1 && activeCellIndex >= 0 && !scaleDetector.isInProgress) {
                    val dx = event.x - lastFocusX
                    val dy = event.y - lastFocusY
                    lastFocusX = event.x
                    lastFocusY = event.y
                    updateTransform(activeCellIndex) { current ->
                        current.copy(
                            offsetX = current.offsetX + dx,
                            offsetY = current.offsetY + dy,
                        )
                    }
                }
            }
        }
        return true
    }

    private inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            if (activeCellIndex < 0) return false
            updateTransform(activeCellIndex) { current ->
                current.copy(scale = current.scale * detector.scaleFactor)
            }
            return true
        }
    }

    private inner class GestureListener : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent): Boolean = true

        override fun onDoubleTap(e: MotionEvent): Boolean {
            val data = renderData ?: return false
            val index = CollageRenderer.findCellIndexAt(
                layout = data.layout,
                gapPx = data.gapPx,
                canvasWidth = width.toFloat(),
                canvasHeight = height.toFloat(),
                x = e.x,
                y = e.y,
            )
            if (index >= 0) {
                activeCellIndex = index
                listener?.onCellDoubleTap(index)
                return true
            }
            return false
        }
    }

    private fun updateTransform(index: Int, block: (CellTransform) -> CellTransform) {
        val data = renderData ?: return
        val bitmap = data.bitmaps.getOrNull(index) ?: return
        val rects = CollageRenderer.computeCellRects(
            layout = data.layout,
            gapPx = data.gapPx,
            canvasWidth = width.toFloat(),
            canvasHeight = height.toFloat(),
        )
        val rect = rects.getOrNull(index) ?: return
        val current = data.transforms.getOrNull(index) ?: CellTransform()
        var updated = block(current)
        updated = CollageRenderer.clampPan(bitmap, rect, updated)
        listener?.onCellTransformChanged(index, updated)
    }
}
