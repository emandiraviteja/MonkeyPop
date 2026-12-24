package com.ravlal.monkeypop.game.effect

import com.ravlal.monkeypop.game.Layer
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.sprite.Sprite

class ItemEffect(game: Game, drawableId: Int) : Sprite(game, drawableId, 256) {
    private val baseScale = 300f * mPixelFactor / maxOf(mWidth, mHeight, 1)
    private var startX = 0f
    private var startY = 0f
    private var elapsed = 0L

    init {
        mLayer = Layer.EFFECT_LAYER
    }

    fun activate(x: Float, y: Float) {
        startX = x
        startY = y
        elapsed = 0L
        onUpdate(0L)
        if (!isActive) addToGame()
    }

    override fun onUpdate(elapsedMillis: Long) {
        elapsed += elapsedMillis
        val t = (elapsed / 650f).coerceIn(0f, 1f)
        val progress = t * t * (3f - 2f * t)
        mX = startX + (mGame.screenWidth * 0.84f - startX) * progress - mWidth / 2f
        mY = startY * (1f - progress) - mHeight / 2f
        mScale = baseScale * (1.1f - 0.7f * progress)
        mAlpha = 255f * ((1f - t) * 5f).coerceIn(0f, 1f)
        if (t >= 1f) removeFromGame()
    }
}
