package com.sajedoon.app.ui.quran

import android.content.Context
import android.graphics.Matrix
import android.graphics.PointF
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.appcompat.widget.AppCompatImageView

class ZoomableImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatImageView(context, attrs, defStyleAttr) {

    private val matrixVals = FloatArray(9)
    private val drawMatrix = Matrix()
    private var currentScale = 1f
    private val minScale = 1f
    private val maxScale = 4f
    private var baseScale = 1f
    private val lastTouch = PointF()
    private var isDragging = false

    var onSingleTapListener: (() -> Unit)? = null

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val factor = detector.scaleFactor
                val target = (currentScale * factor).coerceIn(minScale, maxScale)
                val applied = target / currentScale
                currentScale = target
                drawMatrix.postScale(applied, applied, detector.focusX, detector.focusY)
                fixTranslation()
                imageMatrix = drawMatrix
                parent?.requestDisallowInterceptTouchEvent(currentScale > 1.02f)
                return true
            }
        }
    )

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                onSingleTapListener?.invoke()
                return true
            }

            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (currentScale > 1.2f) {
                    resetZoom()
                } else {
                    val target = 2.2f
                    val factor = target / currentScale
                    currentScale = target
                    drawMatrix.postScale(factor, factor, e.x, e.y)
                    fixTranslation()
                    imageMatrix = drawMatrix
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
                return true
            }
        }
    )

    init {
        scaleType = ScaleType.MATRIX
    }

    override fun setImageDrawable(drawable: Drawable?) {
        super.setImageDrawable(drawable)
        post { resetZoom() }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        resetZoom()
    }

    fun resetZoom() {
        val d = drawable ?: return
        if (width == 0 || height == 0 || d.intrinsicWidth <= 0 || d.intrinsicHeight <= 0) return

        val scaleX = width.toFloat() / d.intrinsicWidth.toFloat()
        val scaleY = height.toFloat() / d.intrinsicHeight.toFloat()
        baseScale = minOf(scaleX, scaleY)
        currentScale = 1f

        val dx = (width - d.intrinsicWidth * baseScale) / 2f
        val dy = (height - d.intrinsicHeight * baseScale) / 2f
        drawMatrix.reset()
        drawMatrix.postScale(baseScale, baseScale)
        drawMatrix.postTranslate(dx, dy)
        imageMatrix = drawMatrix
        parent?.requestDisallowInterceptTouchEvent(false)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouch.set(event.x, event.y)
                isDragging = currentScale > 1.02f
                parent?.requestDisallowInterceptTouchEvent(isDragging)
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress && currentScale > 1.02f && event.pointerCount == 1) {
                    val dx = event.x - lastTouch.x
                    val dy = event.y - lastTouch.y
                    drawMatrix.postTranslate(dx, dy)
                    fixTranslation()
                    imageMatrix = drawMatrix
                    lastTouch.set(event.x, event.y)
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
            }
        }
        return true
    }

    private fun fixTranslation() {
        val d = drawable ?: return
        drawMatrix.getValues(matrixVals)
        val transX = matrixVals[Matrix.MTRANS_X]
        val transY = matrixVals[Matrix.MTRANS_Y]
        val totalScale = matrixVals[Matrix.MSCALE_X]
        val contentW = d.intrinsicWidth * totalScale
        val contentH = d.intrinsicHeight * totalScale

        val fixX = when {
            contentW <= width -> (width - contentW) / 2f - transX
            transX > 0f -> -transX
            transX + contentW < width -> width - (transX + contentW)
            else -> 0f
        }
        val fixY = when {
            contentH <= height -> (height - contentH) / 2f - transY
            transY > 0f -> -transY
            transY + contentH < height -> height - (transY + contentH)
            else -> 0f
        }
        if (fixX != 0f || fixY != 0f) {
            drawMatrix.postTranslate(fixX, fixY)
        }
    }
}
