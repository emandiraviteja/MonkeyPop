package com.ravlal.monkeypop.game.bubble

import android.graphics.Canvas
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.Layer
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

    private val mExplosionParticleSystem: ParticleSystem
    private val mLightParticleSystem: ParticleSystem
    private val mScoreEffect: ScoreEffect
    private val mFloaterEffect: FloaterEffect
    @Volatile private var hinted = false

    private val mSpeedY: Float = mPixelFactor * 3000f / 1000f
    private var mScaleSpeed: Float = 0f
    private var mAlphaSpeed: Float = 0f
    private var mShiftPosition: Float = 0f
    private var mShiftTotalTime: Long = 0L
    private var mPopTotalTime: Long = 0L

    private var mShiftDown: Boolean = false
    private var mShiftUp: Boolean = false
    private var mPop: Boolean = false

    init {
        setCollisionShape(CircleCollisionShape(mWidth, mHeight))
        setCollisionTypeForColor(bubbleColor)
        mExplosionParticleSystem = ParticleSystem(game, R.drawable.sparkle, EXPLOSION_PARTICLES)
            .setDurationPerParticle(800)
            .setSpeedX(-600f, 600f)
            .setSpeedY(-600f, 600f)
            .setAccelerationY(1f)
            .setInitialRotation(0, 360)
            .setRotationSpeed(-720f, 720f)
            .setAlpha(255f, 0f, 400)
            .setScale(1f, 0f, 400)
            .setLayer(Layer.EFFECT_LAYER)
        mLightParticleSystem = ParticleSystem(game, R.drawable.circle_light, 1)
            // Keep the pop flash small and brief so rapid chains don't look
            // like white placeholder bubbles covering the remaining board.
            .setDurationPerParticle(180)
            .setAlpha(150f, 0f, 140)
            .setScale(0f, 1.05f)
            .setLayer(Layer.EFFECT_LAYER)
        mScoreEffect = ScoreEffect(game, bubbleColor.scoreDrawableId)
        mFloaterEffect = FloaterEffect(game, bubbleColor.drawableId)
        mLayer = Layer.BUBBLE_LAYER
    }

    fun setBubbleColor(bubbleColor: BubbleColor) {
        hinted = false
        val wasBlank = mBubbleColor == BubbleColor.BLANK
        // A rapid shot can occupy a cell while the old pop is still shrinking.
        if (wasBlank) {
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
        if (bubbleColor != BubbleColor.BLANK) {
            mScoreEffect.setSpriteBitmap(bubbleColor.scoreDrawableId)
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
        if (hinted && mBubbleColor != BubbleColor.BLANK) {
            HintEffect.draw(canvas, mX, mY, mWidth.toFloat())
        }
    }

    override fun onRemove() {
        hinted = false
    }

    override fun onUpdate(elapsedMillis: Long) {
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
        get() = mShiftUp || mShiftDown

    fun addHint() {
        hinted = mBubbleColor != BubbleColor.BLANK
    }

    fun removeHint() {
        hinted = false
    }

    companion object {
        private const val EXPLOSION_PARTICLES = 6
    }
}
