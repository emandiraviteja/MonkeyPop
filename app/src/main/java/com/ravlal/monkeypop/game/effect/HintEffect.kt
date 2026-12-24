package com.ravlal.monkeypop.game.effect

import android.graphics.Canvas
import android.graphics.Paint

// Draw inside the live sprite. A separate hint sprite can outlive its grid cell.
internal object HintEffect {
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0xBFFFFFFF.toInt()
        strokeWidth = 0.06f
    }

    fun draw(canvas: Canvas, x: Float, y: Float, diameter: Float) {
        val saved = canvas.save()
        canvas.translate(x + diameter / 2f, y + diameter / 2f)
        canvas.scale(diameter, diameter)
        canvas.drawCircle(0f, 0f, 0.44f, ring)
        canvas.restoreToCount(saved)
    }
}
