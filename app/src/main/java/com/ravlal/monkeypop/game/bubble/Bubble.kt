package com.ravlal.monkeypop.game.bubble

import android.graphics.Canvas
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.Layer
import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.monkeypop.game.bubble.type.DummyBubble
import com.ravlal.monkeypop.game.bubble.type.LargeObstacleBubble
import com.ravlal.monkeypop.game.bubble.type.LockedBubble
import com.ravlal.monkeypop.game.bubble.type.ObstacleBubble
import com.ravlal.monkeypop.game.effect.FloaterEffect
import com.ravlal.monkeypop.game.effect.HintEffect
import com.ravlal.monkeypop.game.effect.ScoreEffect
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.collision.CollisionType
import com.ravlal.ravlal_gameengine.collision.shape.CircleCollisionShape
import com.ravlal.ravlal_gameengine.entity.particles.ParticleSystem
import com.ravlal.ravlal_gameengine.entity.sprite.CollidableSprite

open class Bubble(game: Game, bubbleColor: BubbleColor, maxDimensionPx: Int = 0) :
    CollidableSprite(game, bubbleColor.drawableId, maxDimensionPx) {

    @JvmField
    var mRow: Int = 0

    @JvmField
    var mCol: Int = 0

    @JvmField
    var mBubbleColor: BubbleColor = bubbleColor

    @JvmField
    var mDepth: Int = -1

    @JvmField
    var mDiscover: Boolean = false

    @JvmField
    val mEdges: Array<Bubble?> = arrayOfNulls(6)

    private val mExplosionParticleSystem by lazy {
        ParticleSystem(game, R.drawable.sparkle, EXPLOSION_PARTICLES)
            .setDurationPerParticle(800)
            .setSpeedX(-600f, 600f)
            .setSpeedY(-600f, 600f)
            .setAccelerationY(1f)
            .setInitialRotation(0, 360)
            .setRotationSpeed(-720f, 720f)
            .setAlpha(255f, 0f, 400)
            .setScale(1f, 0f, 400)
            .setLayer(Layer.EFFECT_LAYER)
    }
    private val mLightParticleSystem by lazy {
        ParticleSystem(game, R.drawable.circle_light, 1)
            .setDurationPerParticle(180)
            .setAlpha(150f, 0f, 140)
            .setScale(0f, 1.05f)
            .setLayer(Layer.EFFECT_LAYER)
    }
    private var lastBubbleColor = bubbleColor
    private val mScoreEffect by lazy { ScoreEffect(game, lastBubbleColor.scoreDrawableId) }
    private val mFloaterEffect by lazy { FloaterEffect(game, mBubbleColor.drawableId) }
    @Volatile private var hinted = false
    @Volatile private var decoyRevealed = false
    private val decoyBubble = (game.level as? MyLevel)?.mLevelType in
        setOf(LevelType.DECOY_BUBBLES, LevelType.DECOY_GATE_TIMED)
    private val decoyPaint by lazy { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }

    private val mSpeedY: Float = mPixelFactor * 3000f / 1000f
    private var mScaleSpeed: Float = 0f
    private var mAlphaSpeed: Float = 0f
    private var mShiftPosition: Float = 0f
    private var mShiftTotalTime: Long = 0L
    private var mPopTotalTime: Long = 0L

    private var mShiftDown: Boolean = false
    private var mShiftUp: Boolean = false
    private var mPop: Boolean = false
    private var ringMillis = 0L
    private var ringFromX = 0f
    private var ringFromY = 0f
    private var ringToX = 0f
    private var ringToY = 0f

    fun animateRingMove(fromX: Float, fromY: Float) {
        ringToX = mX
        ringToY = mY
        ringFromX = fromX
        ringFromY = fromY
        ringMillis = 300L
        mX = fromX
        mY = fromY
    }

    init {
        setCollisionShape(CircleCollisionShape(mWidth, mHeight))
        setCollisionTypeForColor(bubbleColor)

    }

    fun setBubbleColor(bubbleColor: BubbleColor) {
        if (bubbleColor != BubbleColor.BLANK) lastBubbleColor = bubbleColor
        hinted = false
        val wasBlank = mBubbleColor == BubbleColor.BLANK
        // A rapid shot can occupy a cell while the old pop is still shrinking.
        if (wasBlank) {
            decoyRevealed = false
            mPop = false
            mDepth = -1
            mScaleSpeed = 0f
            mAlphaSpeed = 0f
            mScale = 1f
            mAlpha = 255f
        }
        mBubbleColor = bubbleColor
        setSpriteBitmap(bubbleColor.drawableId)
        setCollisionTypeForColor(bubbleColor)
        if (bubbleColor == BubbleColor.BLANK) {
            // A popped cell stops receiving updates before a delayed shift ends.
            if (isShifting) {
                mY = mShiftPosition
                mShiftDown = false
                mShiftUp = false
                mShiftPosition = 0f
            }
            if (isActive) removeFromGame()
        } else if (wasBlank && !isActive) {
            addToGame()
        }
    }

    private fun setCollisionTypeForColor(bubbleColor: BubbleColor) {
        if (bubbleColor == BubbleColor.BLANK || bubbleColor == BubbleColor.DUMMY) {
            setCollisionType(CollisionType.NONE)
        } else {
            setCollisionType(CollisionType.PASSIVE)
        }
    }

    fun setPosition(x: Float, y: Float, row: Int, col: Int) {
        mX = x
        mY = y
        mRow = row
        mCol = col
    }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        if (decoyBubble && !decoyRevealed && mBubbleColor != BubbleColor.BLANK) {
            val radius = minOf(mWidth, mHeight) * 0.48f
            val cx = mX + mWidth / 2f
            val cy = mY + mHeight / 2f
            decoyPaint.color = 0xFF263B55.toInt()
            canvas.drawCircle(cx, cy, radius, decoyPaint)
            decoyPaint.color = android.graphics.Color.WHITE
            decoyPaint.textAlign = android.graphics.Paint.Align.CENTER
            decoyPaint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            decoyPaint.textSize = radius * 1.25f
            canvas.drawText("?", cx, cy - (decoyPaint.ascent() + decoyPaint.descent()) / 2f, decoyPaint)
        }
        if (hinted && mBubbleColor != BubbleColor.BLANK) {
            HintEffect.draw(canvas, mX, mY, mWidth.toFloat())
        }
    }

    override fun onRemove() {
        hinted = false
    }

    override fun onUpdate(elapsedMillis: Long) {
        if (ringMillis > 0L) {
            ringMillis = (ringMillis - elapsedMillis).coerceAtLeast(0L)
            val t = 1f - ringMillis / 300f
            mX = ringFromX + (ringToX - ringFromX) * t
            mY = ringFromY + (ringToY - ringFromY) * t
            return
        }
        checkPopBubble(elapsedMillis)
        updatePosition(elapsedMillis)
        updateShape(elapsedMillis)
    }

    private fun checkPopBubble(elapsedTimeMillis: Long) {
        if (mPop) {
            mPopTotalTime += elapsedTimeMillis
            if (mPopTotalTime > mDepth * 80L) {
                mExplosionParticleSystem.oneShot(
                    mX + mWidth / 2f,
                    mY + mHeight / 2f,
                    EXPLOSION_PARTICLES
                )
                mLightParticleSystem.oneShot(mX + mWidth / 2f, mY + mHeight / 2f, 1)
                mScoreEffect.setSpriteBitmap(lastBubbleColor.scoreDrawableId)
                mScoreEffect.activate(mX + mWidth / 2f, mY + mHeight / 2f)
                checkLockedBubble()
                mScaleSpeed = -2f / 1000f
                mAlphaSpeed = -500f / 1000f
                mGame.soundManager.playSound(MySoundEvent.BUBBLE_POP)
                mDepth = -1
                mPop = false
            }
        }
    }

    private fun updatePosition(elapsedTimeMillis: Long) {
        if (mShiftDown) {
            mShiftTotalTime += elapsedTimeMillis
            if (mShiftTotalTime > 800) {
                mY += mSpeedY * elapsedTimeMillis
                if (mY >= mShiftPosition) {
                    mY = mShiftPosition
                    mShiftPosition = 0f
                    mShiftDown = false
                }
            }
        }
        if (mShiftUp) {
            mY -= mSpeedY * elapsedTimeMillis
            if (mY <= mShiftPosition) {
                mY = mShiftPosition
                mShiftPosition = 0f
                mShiftUp = false
            }
        }
    }

    private fun updateShape(elapsedTimeMillis: Long) {
        mScale += mScaleSpeed * elapsedTimeMillis
        mAlpha += mAlphaSpeed * elapsedTimeMillis
        if (mScale <= 0f) {
            setBubbleColor(BubbleColor.BLANK)
            mScaleSpeed = 0f
            mAlphaSpeed = 0f
            mScale = 1f
            mAlpha = 255f
        }
    }

    open fun popBubble() {
        if (mBubbleColor == BubbleColor.BLANK) {
            return
        }
        hinted = false
        lastBubbleColor = mBubbleColor
        mBubbleColor = BubbleColor.BLANK
        setCollisionTypeForColor(BubbleColor.BLANK)
        gameEvent(MyGameEvent.BUBBLE_POP)
        mPopTotalTime = 0L
        mPop = true
    }

    open fun popFloater() {
        if (mBubbleColor == BubbleColor.BLANK) {
            return
        }
        mFloaterEffect.setSpriteBitmap(mBubbleColor.drawableId)
        mFloaterEffect.activate(mX + mWidth / 2f, mY + mHeight / 2f)
        gameEvent(MyGameEvent.BUBBLE_POP)
        // Keep this bubble object alive until its detached floater effect ends;
        // it no longer collides or draws as a bubble.
        hinted = false
        mBubbleColor = BubbleColor.BLANK
        setSpriteBitmap(BubbleColor.BLANK.drawableId)
        setCollisionTypeForColor(BubbleColor.BLANK)
    }

    fun checkLockedBubble() {
        for (b in mEdges) {
            if (b is LockedBubble && b.mIsLocked) {
                b.popBubble()
            }
        }
    }

    fun checkObstacleBubble() {
        for (b in mEdges) {
            when (b) {
                is ObstacleBubble -> {
                    if (b.mIsObstacle) {
                        b.popBubble()
                        popBubble()
                    }
                }
                is LargeObstacleBubble -> {
                    if (b.mIsObstacle) {
                        b.popBubble()
                        popBubble()
                    }
                }
                is DummyBubble -> {
                    val targetBubble = b.mTargetBubble
                    if (targetBubble is LargeObstacleBubble && !mEdges.contains(targetBubble)) {
                        b.popBubble()
                        popBubble()
                    }
                }
            }
        }
    }

    open fun getCollidedBubble(collidableSprite: CollidableSprite): Bubble? {
        return if (collidableSprite.mY > mY + mHeight / 2f) {
            if (collidableSprite.mX > mX) mEdges[5] else mEdges[4]
        } else {
            if (collidableSprite.mX > mX) mEdges[3] else mEdges[2]
        }
    }

    fun shiftBubble(shiftDistance: Float) {
        if (!isActive || (mBubbleColor == BubbleColor.BLANK && !mPop && mScaleSpeed == 0f)) {
            mY += shiftDistance
            mShiftDown = false
            mShiftUp = false
            mShiftPosition = 0f
            return
        }
        if (shiftDistance > 0f) {
            mShiftDown = true
        } else {
            mShiftUp = true
        }
        mShiftPosition = mY + shiftDistance
        mShiftTotalTime = 0L
    }

    val isShifting: Boolean
        get() = mShiftUp || mShiftDown || ringMillis > 0L

    fun addHint() {
        hinted = mBubbleColor != BubbleColor.BLANK
    }

    fun revealDecoy() {
        decoyRevealed = true
    }

    fun removeHint() {
        hinted = false
    }

    companion object {
        private const val EXPLOSION_PARTICLES = 6
    }
}
