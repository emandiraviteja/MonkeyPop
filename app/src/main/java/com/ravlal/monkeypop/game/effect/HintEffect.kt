package com.ravlal.monkeypop.game.effect

import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import kotlin.math.sin

// Draw inside the live sprite. A separate hint sprite can outlive its grid cell.
internal object HintEffect {
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0xBFFFFFFF.toInt()
        strokeWidth = 0.06f
    }

    private val targetOuterGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0x88FFEA00.toInt()
        strokeWidth = 0.14f
    }

    private val targetInnerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0xFFFFD600.toInt()
        strokeWidth = 0.075f
    }

    fun draw(canvas: Canvas, x: Float, y: Float, diameter: Float) {
        val saved = canvas.save()
        canvas.translate(x + diameter / 2f, y + diameter / 2f)
        canvas.scale(diameter, diameter)
        canvas.drawCircle(0f, 0f, 0.44f, ring)
        canvas.restoreToCount(saved)
    }

    /** Pulsing golden double-ring highlighting 1–2 remaining targets during the "Almost There!" save flow. */
    fun drawTargetHighlight(canvas: Canvas, x: Float, y: Float, diameter: Float) {
        val pulse = (sin(SystemClock.uptimeMillis() * 0.0085) * 0.5 + 0.5).toFloat()
        val outerRadius = 0.49f + pulse * 0.12f
        val innerRadius = 0.46f + pulse * 0.04f
        targetOuterGlow.alpha = (95 + pulse * 115).toInt().coerceIn(0, 255)
        targetInnerRing.alpha = (195 + pulse * 60).toInt().coerceIn(0, 255)

        val saved = canvas.save()
        canvas.translate(x + diameter / 2f, y + diameter / 2f)
        canvas.scale(diameter, diameter)
        canvas.drawCircle(0f, 0f, outerRadius, targetOuterGlow)
        canvas.drawCircle(0f, 0f, innerRadius, targetInnerRing)
        canvas.restoreToCount(saved)
    }
}
