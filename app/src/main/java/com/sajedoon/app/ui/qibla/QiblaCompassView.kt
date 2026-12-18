package com.sajedoon.app.ui.qibla

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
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

    var isArabicLabels: Boolean = true
        set(value) {
            field = value
            invalidate()
        }

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 7f
        color = Color.parseColor("#D4AF37")
    }

    private val innerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.parseColor("#44F0D78C")
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#D9081F21")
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

    private val kaabaHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#40D4AF37")
    }

    private val kaabaBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#101010")
    }

    private val kaabaStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.5f
        color = Color.parseColor("#F0D78C")
    }

    private val kaabaGoldBandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#E5C158")
    }

    private val centerPivotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#F0D78C")
    }

    fun isFacingQibla(): Boolean {
        val diff = abs(((qiblaBearingDegrees - azimuthDegrees + 540f) % 360f) - 180f)
        return diff <= 5f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = minOf(cx, cy) - 24f

        val aligned = isFacingQibla()
        val accentColor = if (aligned) Color.parseColor("#38D39F") else Color.parseColor("#D4AF37")
        ringPaint.color = accentColor
        qiblaArrowPaint.color = accentColor
        kaabaHaloPaint.color = if (aligned) Color.parseColor("#5538D39F") else Color.parseColor("#40D4AF37")

        // Base compass dial
        canvas.drawCircle(cx, cy, radius, fillPaint)
        canvas.drawCircle(cx, cy, radius, ringPaint)
        canvas.drawCircle(cx, cy, radius - 34f, innerRingPaint)

        // Fixed top-center alignment notch (target for the Kaaba icon)
        val notchPath = Path().apply {
            moveTo(cx, cy - radius + 16f)
            lineTo(cx - 14f, cy - radius - 8f)
            lineTo(cx + 14f, cy - radius - 8f)
            close()
        }
        canvas.drawPath(notchPath, qiblaArrowPaint)

        // Rotate compass rose opposite to device azimuth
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

        val labelN = if (isArabicLabels) "ش" else "N"
        val labelS = if (isArabicLabels) "ج" else "S"
        val labelE = if (isArabicLabels) "ق" else "E"
        val labelW = if (isArabicLabels) "غ" else "W"

        cardinalPaint.color = Color.parseColor("#FF6B6B")
        canvas.drawText(labelN, cx, cy - radius + 58f, cardinalPaint)
        cardinalPaint.color = Color.WHITE
        canvas.drawText(labelS, cx, cy + radius - 34f, cardinalPaint)
        canvas.drawText(labelE, cx + radius - 46f, cy + 12f, cardinalPaint)
        canvas.drawText(labelW, cx - radius + 46f, cy + 12f, cardinalPaint)

        // Subtle North reference pointer
        val northPath = Path().apply {
            moveTo(cx, cy - radius * 0.48f)
            lineTo(cx - 7f, cy)
            lineTo(cx + 7f, cy)
            close()
        }
        canvas.drawPath(northPath, northNeedlePaint)

        // Qibla Pointer + Prominent Kaaba Icon rotated to Qibla bearing
        canvas.save()
        canvas.rotate(qiblaBearingDegrees, cx, cy)

        // Shaft + arrowhead pointing toward Kaaba
        val qiblaShaft = Path().apply {
            moveTo(cx, cy - radius + 12f)
            lineTo(cx - 18f, cy - radius + 46f)
            lineTo(cx - 6f, cy - radius + 42f)
            lineTo(cx - 6f, cy + 28f)
            lineTo(cx + 6f, cy + 28f)
            lineTo(cx + 6f, cy - radius + 42f)
            lineTo(cx + 18f, cy - radius + 46f)
            close()
        }
        canvas.drawPath(qiblaShaft, qiblaArrowPaint)

        // Prominent, unmistakable Kaaba Emblem near the pointer tip
        val kaabaCy = cy - radius + 82f
        val halfSize = 24f
        canvas.drawCircle(cx, kaabaCy, halfSize + 10f, kaabaHaloPaint)

        val kaabaRect = RectF(
            cx - halfSize,
            kaabaCy - halfSize,
            cx + halfSize,
            kaabaCy + halfSize
        )
        canvas.drawRoundRect(kaabaRect, 6f, 6f, kaabaBodyPaint)
        canvas.drawRoundRect(kaabaRect, 6f, 6f, kaabaStrokePaint)

        // Golden Kiswah Belt (Hizam) across the upper third of the Kaaba
        val beltTop = kaabaCy - halfSize + 11f
        canvas.drawRect(
            cx - halfSize + 3f,
            beltTop,
            cx + halfSize - 3f,
            beltTop + 6.5f,
            kaabaGoldBandPaint
        )

        // Golden Kaaba Door on the lower right side
        canvas.drawRoundRect(
            RectF(
                cx + 3f,
                kaabaCy + 2f,
                cx + 13f,
                kaabaCy + halfSize - 3f
            ),
            2f,
            2f,
            kaabaGoldBandPaint
        )

        // Center compass pivot dot
        canvas.drawCircle(cx, cy, 9f, centerPivotPaint)
        canvas.restore()

        canvas.restore()
    }
}
