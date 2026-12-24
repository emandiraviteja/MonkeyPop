package com.ravlal.monkeypop.game.effect

import android.view.animation.OvershootInterpolator
import com.ravlal.monkeypop.game.Layer
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.sprite.Sprite

class ScoreEffect(game: Game, drawableId: Int) : Sprite(game, drawableId) {

    private val speedY = -mPixelFactor * 500 / 1000f
    private val alphaSpeed = -350 / 1000f
    private val interpolator = OvershootInterpolator()
    private var totalTime = 0L

    init {
        mLayer = Layer.EFFECT_LAYER
    }

    fun activate(x: Float, y: Float) {
        mX = x - mWidth / 2f
        mY = y - mHeight / 2f
        mScale = 0f
        mAlpha = 255f
        if (!isActive) addToGame()
        totalTime = 0L
    }

    override fun onUpdate(elapsedMillis: Long) {
        if ((mGame as? com.ravlal.monkeypop.game.MyGame)?.gameController?.isFinishing == true) {
            removeFromGame()
            return
        }
        totalTime += elapsedMillis
        if (totalTime >= 1200L) {
            removeFromGame()
            totalTime = 0L
        } else if (totalTime <= TIME_TO_ENLARGE) {
            mScale = interpolator.getInterpolation(totalTime * 1f / TIME_TO_ENLARGE)
        } else {
            mY += speedY * elapsedMillis
            mAlpha += alphaSpeed * elapsedMillis
        }
    }

    companion object {
        private const val TIME_TO_ENLARGE = 500
    }
}
