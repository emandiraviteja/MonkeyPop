package com.ravlal.monkeypop.game.counter.combo

import android.view.animation.OvershootInterpolator
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.Layer
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.sprite.Sprite

class ComboText(game: Game) : Sprite(game, R.drawable.text_wow, 512) {

    private val alphaSpeed = -800 / 1000f
    private val interpolator = OvershootInterpolator()
    private var totalTime = 0L

    init {
        mLayer = Layer.TEXT_LAYER
    }

    fun activate(combo: Combo) {
        mX = mGame.screenWidth / 2f - mWidth / 2f
        mY = mGame.screenHeight / 3f - mHeight / 2f
        mScale = 5f
        mAlpha = 255f
        setSpriteBitmapSampled(combo.drawableId, 512)
        addToGame()
        mGame.soundManager.playSound(MySoundEvent.COMBO)
        totalTime = 0L
    }

    override fun onUpdate(elapsedMillis: Long) {
        totalTime += elapsedMillis
        if (totalTime >= 1300L) {
            removeFromGame()
            totalTime = 0L
        } else if (totalTime <= TIME_TO_SHRINK) {
            mScale = 5f - 3f * interpolator.getInterpolation(totalTime * 1f / TIME_TO_SHRINK)
        } else if (totalTime >= 1000L) {
            mAlpha += alphaSpeed * elapsedMillis
        }
    }

    companion object {
        private const val TIME_TO_SHRINK = 300
    }
}
