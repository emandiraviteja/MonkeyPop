package com.ravlal.monkeypop.game.bubble.type

import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.bubble.Bubble
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.particles.ParticleSystem

class LockedBubble(game: Game, private val mUnlockBubbleColor: BubbleColor) :
    Bubble(game, BubbleColor.LOCKED) {

    private val explosionCount: Int =
        com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.scaleParticles(EXPLOSION_PARTICLES, game)
    private val mExplosionParticleSystem: ParticleSystem =
        ParticleSystem(game, R.drawable.ice_particle, explosionCount)
            .setLayer(4)
            .setDurationPerParticle(600)
            .setSpeedX(-800f, 800f)
            .setSpeedY(-800f, 800f)
            .setInitialRotation(0, 360)
            .setRotationSpeed(-720f, 720f)
            .setAlpha(255f, 0f, 300)
            .setScale(1f, 0f, 300)

    @JvmField
    var mIsLocked: Boolean = true

    fun restoreCheckpoint(locked: Boolean) { mIsLocked = locked }

    override fun popBubble() {
        if (mIsLocked) {
            unlock()
        } else {
            super.popBubble()
        }
    }

    override fun popFloater() {
        if (mIsLocked) {
            mIsLocked = false
        }
        super.popFloater()
    }

    private fun unlock() {
        mExplosionParticleSystem.oneShot(mX + mWidth / 2f, mY + mHeight / 2f, explosionCount)
        setBubbleColor(mUnlockBubbleColor)
        mIsLocked = false
    }

    companion object {
        private const val EXPLOSION_PARTICLES = 8
    }
}
