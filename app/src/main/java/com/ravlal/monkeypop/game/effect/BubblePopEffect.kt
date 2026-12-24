package com.ravlal.monkeypop.game.effect

import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.Layer
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.sprite.AnimatedSprite

class BubblePopEffect(game: Game) : AnimatedSprite(game, R.drawable.bubble_pop_01) {

    private val scaleSpeed = 6 / 1000f

    init {
        mLayer = Layer.EFFECT_LAYER
        mAnimatedBitmaps = arrayOf(
            getBitmapFromId(R.drawable.bubble_pop_01),
            getBitmapFromId(R.drawable.bubble_pop_02),
            getBitmapFromId(R.drawable.bubble_pop_03),
            getBitmapFromId(R.drawable.bubble_pop_04),
            getBitmapFromId(R.drawable.bubble_pop_05)
        )
        mTimePreFrame = 100
    }

    fun activate(x: Float, y: Float) {
        mX = x - mWidth / 2f
        mY = y - mHeight / 2f
        addToGame()
        startAnimation()
    }

    override fun onUpdate(elapsedMillis: Long) {
        mScale += scaleSpeed * elapsedMillis
    }

    override fun onAnimationRepeat() {
        stopAnimation()
        removeFromGame()
    }
}
