package com.ravlal.monkeypop.game.player.dot

import android.graphics.Canvas
import android.graphics.Paint
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.Layer
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.sprite.Sprite

class Dot(game: Game) : Sprite(game, R.drawable.dot_blue) {
    init {
        mLayer = Layer.BACKGROUND_LAYER
        mIsVisible = false
    }

    private val aimingPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    var aimingColor: Int? = null

    override fun draw(canvas: Canvas) {
        val color = aimingColor
        if (color == null) {
            super.draw(canvas)
        } else if (mIsVisible && mAlpha > 0f && mScale > 0f) {
            aimingPaint.color = color
            aimingPaint.alpha = mAlpha.toInt().coerceIn(0, 255)
            canvas.drawCircle(mX + mWidth / 2f, mY + mHeight / 2f,
                minOf(mWidth, mHeight) * mScale / 2f, aimingPaint)
        }
    }

    override fun onUpdate(elapsedMillis: Long) = Unit
}
