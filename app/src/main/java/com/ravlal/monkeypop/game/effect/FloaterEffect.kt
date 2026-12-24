package com.ravlal.monkeypop.game.effect

import com.ravlal.monkeypop.game.Layer
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.sprite.Sprite

class FloaterEffect(game: Game, drawableId: Int) : Sprite(game, drawableId) {

    private val minSpeedX = -mPixelFactor * 1000 / 1000f
    private val maxSpeedX = mPixelFactor * 1000 / 1000f
    private val minSpeedY = -mPixelFactor * 4000 / 1000f
    private val maxSpeedY = -mPixelFactor * 7000 / 1000f
    private val gravity = mPixelFactor * 20 / 1000f

    private var speedX = 0f
    private var speedY = 0f

    init {
        mLayer = Layer.EFFECT_LAYER
    }

    fun activate(x: Float, y: Float) {
        mX = x - mWidth / 2f
        mY = y - mHeight / 2f
        speedX = mGame.random.nextFloat() * (maxSpeedX - minSpeedX) + minSpeedX
        speedY = mGame.random.nextFloat() * (maxSpeedY - minSpeedY) + minSpeedY
        if (!isActive) addToGame()
    }

    override fun onUpdate(elapsedMillis: Long) {
        mX += speedX * elapsedMillis
        mY += speedY * elapsedMillis
        speedY += gravity * elapsedMillis
        if (mY > mGame.screenHeight) {
            removeFromGame()
        }
    }
}
