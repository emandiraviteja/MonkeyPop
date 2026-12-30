package com.ravlal.monkeypop.game.bubble.type

import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.Layer
import com.ravlal.monkeypop.game.bubble.Bubble
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.collision.shape.CircleCollisionShape
import com.ravlal.ravlal_gameengine.collision.shape.RectCollisionShape
import com.ravlal.ravlal_gameengine.entity.particles.ParticleSystem
import com.ravlal.ravlal_gameengine.entity.sprite.CollidableSprite

class LargeObstacleBubble(game: Game) : CompositeBubble(game, BubbleColor.LARGE_OBSTACLE, 512) {

    private val explosionCount: Int =
        com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.scaleParticles(EXPLOSION_PARTICLES, game)
    private val mExplosionParticleSystem: ParticleSystem
    private var mCollisionNum: Int = 0

    @JvmField
    var mIsObstacle: Boolean = true
    private var visualOffsetApplied: Boolean = false

    fun checkpointFlags(): Int = (if (mIsObstacle) 1 else 0) or (if (mCollisionNum.coerceIn(0, 1) == 1) 2 else 0)
    fun restoreCheckpoint(flags: Int) {
        val wasObstacle = mIsObstacle
        mIsObstacle = flags and 1 != 0
        mCollisionNum = (flags shr 1) and 1
        if (mIsObstacle) {
            setCollisionShape(RectCollisionShape(mWidth, mHeight))
            setSpriteBitmapSampled(if (mCollisionNum == 0) R.drawable.bubble_large_wood_01 else R.drawable.bubble_large_wood_02, 512)
            mScale = 1.05f
        } else {
            setCollisionShape(CircleCollisionShape(mWidth, mHeight))
            clearDummyBubble()
            if (wasObstacle) mLayer++
        }
    }

    init {
        setCollisionShape(RectCollisionShape(mWidth, mHeight))
        mExplosionParticleSystem =
            ParticleSystem(game, R.drawable.wood_particle_02, explosionCount)
                .setDurationPerParticle(600)
                .setSpeedX(-2500f, 2500f)
                .setSpeedY(-2500f, 200f)
                .setAccelerationY(5f)
                .setInitialRotation(0, 360)
                .setRotationSpeed(-720f, 720f)
                .setAlpha(255f, 0f, 300)
                .setScale(1f, 0f, 300)
                .setLayer(Layer.EFFECT_LAYER)
        mLayer--
    }

    override fun setPosition(x: Float, y: Float, row: Int, col: Int) {
        super.setPosition(x, y, row, col)
        visualOffsetApplied = false
        applyVisualOffsetIfNeeded()
    }

    private fun applyVisualOffsetIfNeeded() {
        if (!mIsObstacle || visualOffsetApplied) return
        mX -= mWidth / 3f
        visualOffsetApplied = true
    }

    override fun onStart() {
        super.onStart()
        if (mIsObstacle) {
            applyVisualOffsetIfNeeded()
            mScale = 1.05f
            (mEdges[2] as? DummyBubble)?.let(::addDummyBubble)
            (mEdges[3] as? DummyBubble)?.let(::addDummyBubble)
        }
    }

    override fun popBubble() {
        if (mIsObstacle) {
            mCollisionNum++
            if (mCollisionNum >= 2) {
                popLargeObstacle()
            } else {
                setSpriteBitmapSampled(R.drawable.bubble_large_wood_02, 512)
            }
            mGame.soundManager.playSound(MySoundEvent.WOOD_EXPLODE)
        } else {
            super.popBubble()
        }
    }

    override fun popFloater() {
        if (mIsObstacle) {
            popLargeObstacle()
        } else {
            super.popFloater()
        }
    }

    private fun popLargeObstacle() {
        mExplosionParticleSystem.oneShot(mX + mWidth / 2f, mY + mHeight / 2f, explosionCount)
        setBubbleColor(BubbleColor.BLANK)
        setCollisionShape(CircleCollisionShape(mWidth, mHeight))
        clearDummyBubble()
        if (visualOffsetApplied) {
            mX += mWidth
            visualOffsetApplied = false
        }
        mLayer++
        mIsObstacle = false
    }

    override fun getCollidedBubble(collidableSprite: CollidableSprite): Bubble? {
        return if (mIsObstacle) {
            if (collidableSprite.mY > mY + mHeight / 2f) {
                when {
                    collidableSprite.mX > mX + mWidth * 3f / 4f -> mEdges[5]?.mEdges?.get(3)
                    collidableSprite.mX > mX + mWidth / 2f -> mEdges[5]
                    collidableSprite.mX > mX + mWidth / 4f -> mEdges[4]
                    else -> mEdges[4]?.mEdges?.get(2)
                }
            } else {
                if (collidableSprite.mX > mX + mWidth / 2f) mEdges[3]?.mEdges?.get(3)
                else mEdges[2]?.mEdges?.get(2)
            }
        } else {
            super.getCollidedBubble(collidableSprite)
        }
    }

    companion object {
        private const val EXPLOSION_PARTICLES = 10
    }
}
