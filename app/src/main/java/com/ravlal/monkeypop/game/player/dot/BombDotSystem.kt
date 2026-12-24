package com.ravlal.monkeypop.game.player.dot

import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.Layer
import com.ravlal.monkeypop.game.player.booster.BombBubble
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.sprite.Sprite

class BombDotSystem(bombBubble: BombBubble, game: Game) : DotSystem(bombBubble, game) {

    private val mBoosterHint: BoosterHint = BoosterHint(game)

    init {
        setDotBitmap(R.drawable.dot_bomb)
    }

    override fun onUpdate(elapsedMillis: Long) {
        super.onUpdate(elapsedMillis)
        checkHint()
    }

    private fun checkHint() {
        if (!mIsAddToScreen) {
            return
        }
        val slot = preview?.let { mParent.previewSlot(it) }
        mBoosterHint.mIsVisible = slot != null
        if (slot != null) {
            mBoosterHint.setPosition(slot.mX + slot.mWidth / 2f, slot.mY + slot.mHeight / 2f)
        }
    }

    override fun addDot() {
        super.addDot()
        mBoosterHint.addToGame()
    }

    override fun removeDot() {
        super.removeDot()
        mBoosterHint.removeFromGame()
    }

    private class BoosterHint(game: Game) : Sprite(game, R.drawable.bomb_hint, 512) {

        init {
            mLayer = Layer.EFFECT_LAYER
        }

        fun setPosition(x: Float, y: Float) {
            mX = x - mWidth / 2f
            mY = y - mHeight / 2f
        }

        override fun onUpdate(elapsedMillis: Long) {}
    }
}
