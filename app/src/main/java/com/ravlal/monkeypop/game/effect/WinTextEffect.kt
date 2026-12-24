package com.ravlal.monkeypop.game.effect

import android.view.animation.AnticipateInterpolator
import android.view.animation.OvershootInterpolator
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.Layer
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.sprite.Sprite

class WinTextEffect(game: Game) {

    private val overshootInterpolator = OvershootInterpolator()
    private val anticipateInterpolator = AnticipateInterpolator()

    private val textBg = TextBg(game, R.drawable.light_bg)
    private val youText = YouText(game, R.drawable.text_you)
    private val winText = WinText(game, R.drawable.text_win)

    fun activate() {
        textBg.addToGame()
        youText.addToGame()
        winText.addToGame()
    }

    private inner class TextBg(game: Game, drawableId: Int) : Sprite(game, drawableId, 512) {
        private val rotationSpeed = 120 / 1000f
        private val alphaSpeed = -10 / 1000f
        private var totalTime = 0L

        init {
            mLayer = Layer.TEXT_LAYER
        }

        override fun onStart() {
            mX = mGame.screenWidth / 2f - mWidth / 2f
            mY = mGame.screenHeight / 3f - mHeight / 2f
            mScale = 4f
        }

        override fun onUpdate(elapsedMillis: Long) {
            totalTime += elapsedMillis
            if (totalTime >= 1600L) {
                removeFromGame()
                totalTime = 0L
            } else {
                if (totalTime <= TIME_TO_LIVE) {
                    val p = overshootInterpolator.getInterpolation(totalTime * 1f / TIME_TO_LIVE)
                    mScale = 4f * p
                } else if (totalTime >= 1200L) {
                    val p = anticipateInterpolator.getInterpolation((totalTime - 1200) * 1f / TIME_TO_LIVE)
                    mScale = 4f - 4f * p
                    mAlpha += alphaSpeed * elapsedMillis
                }
                mRotation += rotationSpeed * elapsedMillis
            }
        }
    }

    private inner class YouText(game: Game, drawableId: Int) : Sprite(game, drawableId, 512) {
        private val initialX = -mWidth.toFloat()
        private val finalX = game.screenWidth / 2f - mWidth / 2f
        private val valueIncrement = finalX - initialX
        private var totalTime = 0L

        init {
            mLayer = Layer.TEXT_LAYER
        }

        override fun onStart() {
            mX = initialX
            mY = mGame.screenHeight / 3f - mHeight
            mScale = 2f
        }

        override fun onUpdate(elapsedMillis: Long) {
            totalTime += elapsedMillis
            if (totalTime >= 1600L) {
                removeFromGame()
                totalTime = 0L
            } else if (totalTime <= TIME_TO_LIVE) {
                val p = overshootInterpolator.getInterpolation(totalTime * 1f / TIME_TO_LIVE)
                mX = initialX + valueIncrement * p
            } else if (totalTime >= 1200L) {
                val p = anticipateInterpolator.getInterpolation((totalTime - 1200) * 1f / TIME_TO_LIVE)
                mX = finalX - valueIncrement * p
            }
        }
    }

    private inner class WinText(game: Game, drawableId: Int) : Sprite(game, drawableId, 512) {
        private val initialX = game.screenWidth.toFloat()
        private val finalX = game.screenWidth / 2f - mWidth / 2f
        private val valueIncrement = initialX - finalX
        private var totalTime = 0L

        init {
            mLayer = Layer.TEXT_LAYER
        }

        override fun onStart() {
            mX = initialX
            mY = mGame.screenHeight / 3f + mHeight / 2f
            mScale = 2f
        }

        override fun onUpdate(elapsedMillis: Long) {
            totalTime += elapsedMillis
            if (totalTime >= 1600L) {
                removeFromGame()
                totalTime = 0L
            } else if (totalTime <= TIME_TO_LIVE) {
                val p = overshootInterpolator.getInterpolation(totalTime * 1f / TIME_TO_LIVE)
                mX = initialX - valueIncrement * p
            } else if (totalTime >= 1200L) {
                val p = anticipateInterpolator.getInterpolation((totalTime - 1200) * 1f / TIME_TO_LIVE)
                mX = finalX + valueIncrement * p
            }
        }
    }

    companion object {
        private const val TIME_TO_LIVE = 400
    }
}
