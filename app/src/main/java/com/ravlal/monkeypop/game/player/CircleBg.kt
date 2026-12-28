package com.ravlal.monkeypop.game.player

import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.Layer
import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.game.bubble.BubbleSystem
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.sprite.Sprite
import com.ravlal.ravlal_gameengine.event.GameEvent

class CircleBg(game: Game, private val bubbles: BubbleSystem) : Sprite(game, R.drawable.player_circle, 512) {

    @Volatile
    private var bubbleColor: BubbleColor = BubbleColor.BLANK
    private var lastSyncedHeight = 0

    private val drawMatrix = Matrix()
    private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val bubbleFilters: Map<BubbleColor, PorterDuffColorFilter> =
        BubbleColor.entries.take(6).associateWith {
            PorterDuffColorFilter(it.aimingColor, PorterDuff.Mode.SRC_IN)
        }
    private val defaultFilter = PorterDuffColorFilter(DEFAULT_COLOR, PorterDuff.Mode.SRC_IN)

    init {
        mLayer = Layer.BACKGROUND_LAYER
    }

    fun setBubbleColor(color: BubbleColor) {
        bubbleColor = color
    }

    override fun onStart() {
        lastSyncedHeight = mGame.screenHeight
        mX = bubbles.launcherX - mWidth / 2f
        mY = mGame.screenHeight * 4f / 5f - mHeight / 2f
    }

    override fun onUpdate(elapsedMillis: Long) {
        if (bubbles.isMovingLauncher || mGame.screenHeight != lastSyncedHeight) {
            lastSyncedHeight = mGame.screenHeight
            mX = bubbles.launcherX - mWidth / 2f
            mY = mGame.screenHeight * 4f / 5f - mHeight / 2f
        }
        mRotation += ROTATION_SPEED * elapsedMillis
    }

    override fun draw(canvas: Canvas) {
        val bitmap = mBitmap ?: return
        if (bitmap.isRecycled || !mIsVisible || mAlpha <= 0f || mScale <= 0f || mWidth <= 0 || mHeight <= 0) {
            return
        }

        val alphaFactor = (mAlpha / 255f).coerceIn(0f, 1f)
        val effectiveScale = mScale
        val w = mWidth.toFloat()
        val h = mHeight.toFloat()
        val cx = mX + w * 0.5f
        val cy = mY + h * 0.5f

        val bitmapScaleX = (w / bitmap.width.toFloat()) * effectiveScale
        val bitmapScaleY = (h / bitmap.height.toFloat()) * effectiveScale
        val translateFactor = (1f - effectiveScale) * 0.5f
        drawMatrix.reset()
        drawMatrix.postScale(bitmapScaleX, bitmapScaleY)
        drawMatrix.postTranslate(mX + translateFactor * w, mY + translateFactor * h)
        drawMatrix.postRotate(mRotation, cx, cy)

        arrowPaint.colorFilter = bubbleFilters[bubbleColor] ?: defaultFilter
        arrowPaint.alpha = (RING_ALPHA * alphaFactor).toInt().coerceIn(0, 255)
        canvas.drawBitmap(bitmap, drawMatrix, arrowPaint)
    }

    override fun onGameEvent(gameEvent: GameEvent) {
        if (gameEvent == MyGameEvent.SHOW_WIN_DIALOG) {
            removeFromGame()
        }
    }

    companion object {
        private const val DEFAULT_COLOR = 0xFFE6EEF5.toInt()
        private const val RING_ALPHA = 225
        private const val ROTATION_SPEED = -50f / 1000f
    }
}
