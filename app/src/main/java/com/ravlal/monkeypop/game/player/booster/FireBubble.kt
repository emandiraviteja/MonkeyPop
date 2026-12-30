package com.ravlal.monkeypop.game.player.booster

import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.bubble.Bubble
import com.ravlal.monkeypop.game.bubble.BubbleSystem
import com.ravlal.monkeypop.game.player.dot.DotSystem
import com.ravlal.monkeypop.game.player.dot.FireDotSystem
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.particles.ParticleSystem

class FireBubble(bubbleSystem: BubbleSystem, game: Game) :
    BoosterBubble(bubbleSystem, game, R.drawable.fire_bubble) {

    private val mTrailParticleSystem: ParticleSystem =
        ParticleSystem(
            game,
            R.drawable.fire_flame,
            com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.scaleParticles(40, game)
        )
            .setDurationPerParticle(400)
            .setEmissionRate(ParticleSystem.RATE_HIGH)
            .setSpeedX(-800f, 800f)
            .setSpeedY(-800f, 800f)
            .setInitialRotation(0, 360)
            .setRotationSpeed(-720f, 720f)
            .setAlpha(255f, 0f)
            .setScale(1f, 2f)
            .setLayer(mLayer - 1)
    private val mSparkleParticleSystem: ParticleSystem =
        ParticleSystem(
            game,
            R.drawable.fire_particle,
            com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.scaleParticles(10, game)
        )
            .setDurationPerParticle(400)
            .setSpeedX(-1000f, 1000f)
            .setSpeedY(-1000f, 1000f)
            .setInitialRotation(0, 360)
            .setRotationSpeed(-720f, 720f)
            .setAlpha(255f, 0f)
            .setScale(1f, 0.5f)
            .setLayer(mLayer - 1)

    init {
        mPlayerBubbleBg.setSpriteBitmap(R.drawable.fire_bubble_bg)
    }

    override fun createDotSystem(): DotSystem = FireDotSystem(this, mGame)

    override fun onStart() {
        super.onStart()
        mTrailParticleSystem.addToGame()
        mSparkleParticleSystem.addToGame()
        mTrailParticleSystem.setEmissionPosition(mX + mWidth / 2f, mY + mHeight / 2f)
        mSparkleParticleSystem.setEmissionPosition(mX + mWidth / 2f, mY + mHeight / 2f)
        mTrailParticleSystem.emit()
        mSparkleParticleSystem.emit()
    }

    override fun onRemove() {
        super.onRemove()
        mTrailParticleSystem.stopEmit()
        mTrailParticleSystem.removeFromGame()
        mSparkleParticleSystem.stopEmit()
        mSparkleParticleSystem.removeFromGame()
    }

    override fun onUpdate(elapsedMillis: Long) {
        super.onUpdate(elapsedMillis)
        mTrailParticleSystem.setEmissionPosition(mX + mWidth / 2f, mY + mHeight / 2f)
        mSparkleParticleSystem.setEmissionPosition(mX + mWidth / 2f, mY + mHeight / 2f)
    }

    override val piercing = true

    override fun onBubbleShoot() {
        super.onBubbleShoot()
        mGame.soundManager.playSound(MySoundEvent.FIRE_BUBBLE_SHOOT)
    }

    override fun onBubbleHit(bubble: Bubble) = Unit

    override fun onBubbleReset() {
        super.onBubbleReset()
        mTrailParticleSystem.stopEmit()
        mSparkleParticleSystem.stopEmit()
    }
}
