package com.ravlal.monkeypop.game.bubble.type

import android.graphics.Canvas
import android.graphics.Paint
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.bubble.Bubble
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game

/** A key is collected by a neighboring match or when it falls. Gates open after all keys. */
class KeyPieceBubble(game: Game, val gate: Boolean) : Bubble(game, BubbleColor.OBSTACLE) {
    var onCollected: (() -> Unit)? = null
    // Grid cells are reused for fired bubbles after the key or gate disappears.
    private var pieceActive = true
    val isActiveKey: Boolean get() = pieceActive && !gate && mBubbleColor == BubbleColor.OBSTACLE
    private val icon = game.gameActivity.getDrawable(if (gate) R.drawable.key_lock_icon else R.drawable.key_icon)!!.mutate()
    private val badge = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFD76B.toInt() }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        if (!pieceActive || mBubbleColor == BubbleColor.BLANK) return
        val save = canvas.save()
        canvas.translate(mX, mY)
        canvas.scale(mWidth / 48f, mHeight / 48f)
        canvas.drawCircle(24f, 24f, 18f, badge)
        icon.setBounds(5, 5, 43, 43)
        icon.draw(canvas)
        canvas.restoreToCount(save)
    }

    override fun popBubble() {
        if (!pieceActive) {
            super.popBubble()
            return
        }
        if (gate || mBubbleColor == BubbleColor.BLANK) return
        pieceActive = false
        super.popBubble()
        mGame.soundManager.playSound(MySoundEvent.COLLECT_ITEM)
        onCollected?.invoke()
    }

    override fun popFloater() {
        if (!pieceActive) {
            super.popFloater()
            return
        }
        if (gate || mBubbleColor == BubbleColor.BLANK) return
        pieceActive = false
        super.popFloater()
        mGame.soundManager.playSound(MySoundEvent.COLLECT_ITEM)
        onCollected?.invoke()
    }

    fun unlock() {
        if (pieceActive && gate && mBubbleColor != BubbleColor.BLANK) {
            pieceActive = false
            super.popBubble()
        }
    }
}
