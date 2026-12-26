package com.ravlal.monkeypop.game.bubble.type

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import androidx.appcompat.content.res.AppCompatResources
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
    fun checkpointActive(): Boolean = pieceActive
    fun restoreCheckpoint(active: Boolean) { pieceActive = active }
    val isActiveKey: Boolean get() = pieceActive && !gate && mBubbleColor == BubbleColor.OBSTACLE
    private val icon: Drawable? = AppCompatResources.getDrawable(
        game.gameActivity,
        if (gate) R.drawable.key_lock_icon else R.drawable.key_icon
    )?.mutate()
    private val fallbackIconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (gate) 0xFFF2D29B.toInt() else 0xFF7A3B00.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 3f
        strokeCap = Paint.Cap.ROUND
    }

    private val bevelRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            12f, 6f, 36f, 42f,
            if (gate) intArrayOf(0xFFD99A4E.toInt(), 0xFF9C5E22.toInt(), 0xFF5A3010.toInt())
            else intArrayOf(0xFFFFF0A0.toInt(), 0xFFFFC226.toInt(), 0xFFC96D08.toInt()),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    private val medallionFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            19f, 17f, 22f,
            if (gate) intArrayOf(0xFF6B4326.toInt(), 0xFF472814.toInt(), 0xFF281308.toInt())
            else intArrayOf(0xFFFFFCF0.toInt(), 0xFFFFEAB8.toInt(), 0xFFEFBD6B.toInt()),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    private val outerOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.6f
        color = 0xFF4A1F06.toInt()
    }
    private val innerShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f
        color = if (gate) 0x55000000 else 0x80C78234.toInt()
    }
    private val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (gate) 0x26FFFFFF else 0x70FFFFFF
    }
    private val glossOval = RectF(11.5f, 9f, 29f, 15.5f)
    private val softShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x38381404
    }

    override fun draw(canvas: Canvas) {
        if (!pieceActive || mBubbleColor == BubbleColor.BLANK) {
            super.draw(canvas)
            return
        }
        // Locked gates sit on the wooden bubble frame; keys shine as a warm cream-and-gold charm.
        if (gate) super.draw(canvas)
        val save = canvas.save()
        canvas.translate(mX, mY)
        canvas.scale(mWidth / 48f, mHeight / 48f)
        val outerR = if (gate) 19.5f else 22f
        val innerR = outerR - (if (gate) 2.7f else 3.2f)
        if (!gate) canvas.drawCircle(24f, 25.5f, outerR, softShadow)
        canvas.drawCircle(24f, 24f, outerR, bevelRingPaint)
        canvas.drawCircle(24f, 24f, outerR, outerOutline)
        canvas.drawCircle(24f, 24f, innerR, medallionFill)
        canvas.drawCircle(24f, 24f, innerR - 0.8f, innerShadow)
        canvas.drawOval(glossOval, glossPaint)
        val inset = if (gate) 8 else 6
        val drawable = icon
        if (drawable != null) {
            drawable.setBounds(inset, inset, 48 - inset, 48 - inset)
            drawable.draw(canvas)
        } else if (gate) {
            // Simple vector lock fallback if drawable resource cannot be loaded.
            canvas.drawArc(17f, 12f, 31f, 26f, 180f, 180f, false, fallbackIconPaint)
            canvas.drawRoundRect(14f, 20f, 34f, 35f, 3f, 3f, fallbackIconPaint)
        } else {
            // Simple vector key fallback if drawable resource cannot be loaded.
            canvas.drawCircle(19f, 24f, 6f, fallbackIconPaint)
            canvas.drawLine(25f, 24f, 36f, 24f, fallbackIconPaint)
            canvas.drawLine(32f, 24f, 32f, 30f, fallbackIconPaint)
            canvas.drawLine(36f, 24f, 36f, 29f, fallbackIconPaint)
        }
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
