package com.ravlal.monkeypop.game.bubble.type

import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.Layer
import com.ravlal.monkeypop.game.bubble.Bubble
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.particles.ParticleSystem

class ObstacleBubble(game: Game) : Bubble(game, BubbleColor.OBSTACLE) {

    private val explosionCount: Int =
        com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.scaleParticles(EXPLOSION_PARTICLES, game)
    private val mExplosionParticleSystem: ParticleSystem =
        ParticleSystem(game, R.drawable.wood_particle_01, explosionCount)
            .setDurationPerParticle(600)
            .setSpeedX(-800f, 800f)
            .setSpeedY(-800f, 800f)
            .setInitialRotation(0, 360)
            .setRotationSpeed(-720f, 720f)
            .setAlpha(255f, 0f, 300)
            .setScale(1f, 0f, 300)
            .setLayer(Layer.EFFECT_LAYER)

    @JvmField
    var mIsObstacle: Boolean = true

    @JvmField
    var mIsGateDestroyed: Boolean = false

    fun restoreCheckpoint(obstacle: Boolean, destroyed: Boolean = false) {
        mIsObstacle = obstacle
        mIsGateDestroyed = !obstacle && destroyed
    }

    fun setGateOpen(open: Boolean) {
        // Preserve a shot attached while this gate was open or a permanently broken gate cell.
        if (mIsGateDestroyed) return
        if (mBubbleColor != BubbleColor.BLANK && mBubbleColor != BubbleColor.OBSTACLE) return
        mIsObstacle = !open
        setBubbleColor(if (open) BubbleColor.BLANK else BubbleColor.OBSTACLE)
    }

    override fun popBubble() {
        if (mIsObstacle) {
            popObstacle()
        } else {
            super.popBubble()
        }
    }

    override fun popFloater() {
        if (mIsObstacle) {
            popObstacle()
        } else {
            super.popFloater()
        }
    }

    private fun popObstacle() {
        mExplosionParticleSystem.oneShot(mX + mWidth / 2f, mY + mHeight / 2f, explosionCount)
        setBubbleColor(BubbleColor.BLANK)
        mGame.soundManager.playSound(MySoundEvent.WOOD_EXPLODE)
        mIsObstacle = false
        mIsGateDestroyed = true
    }

    companion object {
        private const val EXPLOSION_PARTICLES = 10
    }
}
