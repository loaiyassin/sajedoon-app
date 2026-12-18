package com.sajedoon.app.ui.qibla

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class QiblaCompassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var azimuthDegrees: Float = 0f
        set(value) {
            field = value
            invalidate()
        }

    var qiblaBearingDegrees: Float = 0f
        set(value) {
            field = value
            invalidate()
        }

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        color = Color.parseColor("#D4AF37")
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#CC0A2628")
    }

    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.parseColor("#88F0D78C")
    }

    private val cardinalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 34f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private val qiblaArrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#D4AF37")
    }

    private val northNeedlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#E55353")
    }

    private val kaabaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#111111")
    }

    fun isFacingQibla(): Boolean {
        val diff = abs(((qiblaBearingDegrees - azimuthDegrees + 540f) % 360f) - 180f)
        return diff <= 5f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = minOf(cx, cy) - 18f

        val aligned = isFacingQibla()
        ringPaint.color = if (aligned) Color.parseColor("#38D39F") else Color.parseColor("#D4AF37")
        qiblaArrowPaint.color = if (aligned) Color.parseColor("#38D39F") else Color.parseColor("#D4AF37")

        canvas.drawCircle(cx, cy, radius, fillPaint)
        canvas.drawCircle(cx, cy, radius, ringPaint)

        // Draw compass rose rotated opposite to phone azimuth
        canvas.save()
        canvas.rotate(-azimuthDegrees, cx, cy)

        for (deg in 0 until 360 step 15) {
            val rad = Math.toRadians(deg.toDouble())
            val inner = if (deg % 90 == 0) radius - 26f else radius - 14f
            canvas.drawLine(
                cx + (inner * sin(rad)).toFloat(),
                cy - (inner * cos(rad)).toFloat(),
                cx + ((radius - 4f) * sin(rad)).toFloat(),
                cy - ((radius - 4f) * cos(rad)).toFloat(),
                tickPaint
            )
        }

        cardinalPaint.color = Color.parseColor("#FF6B6B")
        canvas.drawText("N", cx, cy - radius + 56f, cardinalPaint)
        cardinalPaint.color = Color.WHITE
        canvas.drawText("S", cx, cy + radius - 34f, cardinalPaint)
        canvas.drawText("E", cx + radius - 44f, cy + 12f, cardinalPaint)
        canvas.drawText("W", cx - radius + 44f, cy + 12f, cardinalPaint)

        // Small North pointer
        val northPath = Path().apply {
            moveTo(cx, cy - radius * 0.55f)
            lineTo(cx - 8f, cy)
            lineTo(cx + 8f, cy)
            close()
        }
        canvas.drawPath(northPath, northNeedlePaint)

        // Golden Qibla Arrow rotated to Qibla bearing
        canvas.save()
        canvas.rotate(qiblaBearingDegrees, cx, cy)
        val qiblaPath = Path().apply {
            moveTo(cx, cy - radius + 16f)
            lineTo(cx - 22f, cy - radius + 64f)
            lineTo(cx - 7f, cy - radius + 56f)
            lineTo(cx - 7f, cy + 28f)
            lineTo(cx + 7f, cy + 28f)
            lineTo(cx + 7f, cy - radius + 56f)
            lineTo(cx + 22f, cy - radius + 64f)
            close()
        }
        canvas.drawPath(qiblaPath, qiblaArrowPaint)

        // Kaaba mini square emblem near tip
        canvas.drawRect(cx - 12f, cy - 12f, cx + 12f, cy + 12f, kaabaPaint)
        canvas.drawRect(cx - 12f, cy - 12f, cx + 12f, cy + 12f, ringPaint)
        canvas.restore()

        canvas.restore()
    }
}
