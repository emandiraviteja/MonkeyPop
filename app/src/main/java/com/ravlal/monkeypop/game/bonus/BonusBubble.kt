package com.ravlal.monkeypop.game.bonus

import com.ravlal.monkeypop.game.Layer
import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.game.effect.ScoreEffect
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.particles.ParticleSystem
import com.ravlal.ravlal_gameengine.entity.sprite.Sprite

class BonusBubble(
    game: Game,
    bubbleColor: BubbleColor,
    sharedFireworkSystem: ParticleSystem? = null,
    sharedFireworkCount: Int? = null,
    private val trailSystem: ParticleSystem? = null,
    private val trailCount: Int = TRAIL_PARTICLES
) : Sprite(game, bubbleColor.drawableId) {

    private val fireworkCount: Int =
        sharedFireworkCount ?: com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.scaleParticles(
            FIREWORK_PARTICLES,
            game
        )
    private val fireworkSystem: ParticleSystem = sharedFireworkSystem ?: ParticleSystem(
        game,
        bubbleColor.fireworkDrawableId,
        fireworkCount
    )
        .setDurationPerParticle(480)
        .setSpeedAngle(2400f, 2400f)
        .setInitialRotation(0, 360)
        .setRotationSpeed(-840f, 840f)
        .setAlpha(255f, 0f, 220)
        .setScale(1.15f, 0f, 220)
        .setLayer(Layer.EFFECT_LAYER)
    private val scoreEffect = ScoreEffect(game, bubbleColor.bonusScoreDrawableId)

    private val minSpeedX = -mPixelFactor * 1800 / 1000f
    private val maxSpeedX = mPixelFactor * 1800 / 1000f
    private val minSpeedY = -mPixelFactor * 10000 / 1000f
    private val maxSpeedY = -mPixelFactor * 6800 / 1000f
    private val scaleSpeed = -2.4f / 1000f
    private val alphaSpeed = -620f / 1000f
    private val gravity = mPixelFactor * 11 / 1000f

    private var speedX = 0f
    private var speedY = 0f
    private var rotationSpeed = 0f
    private var trailTimer = 0L
    private var flightTime = 0L
    private var pop = false
    private var bonusTimeEndListener: BonusTimeEndListener? = null

    init {
        mLayer = Layer.BUBBLE_LAYER
    }

    fun setBonusTimeEndListener(listener: BonusTimeEndListener?) {
        bonusTimeEndListener = listener
    }

    fun activate(x: Float, y: Float, fanDirection: Float = 0f) {
        mX = x - mWidth / 2f
        mY = y - mHeight / 2f
        val baseVx = mGame.random.nextFloat() * (maxSpeedX - minSpeedX) + minSpeedX
        val fanBias = fanDirection * mPixelFactor * 950 / 1000f
        speedX = baseVx * 0.55f + fanBias
        speedY = mGame.random.nextFloat() * (maxSpeedY - minSpeedY) + minSpeedY
        rotationSpeed = (if (fanDirection >= 0f) 1f else -1f) * (240f + mGame.random.nextFloat() * 220f)
        mScale = 0.85f
        mAlpha = 255f
        trailTimer = 0L
        flightTime = 0L
        pop = false
        addToGame()
    }

    override fun onRemove() {
        bonusTimeEndListener?.onBonusTimeEnd()
    }

    override fun onUpdate(elapsedMillis: Long) {
        updatePosition(elapsedMillis)
        updateShape(elapsedMillis)
    }

    private fun updatePosition(elapsedMillis: Long) {
        if (pop) return
        flightTime += elapsedMillis
        trailTimer += elapsedMillis
        mX += speedX * elapsedMillis
        mY += speedY * elapsedMillis
        speedY += gravity * elapsedMillis
        mRotation += rotationSpeed * elapsedMillis / 1000f

        // Smooth launch-in & energetic anticipation pulse before detonation.
        val pulse = 1.0f + 0.14f * kotlin.math.sin((flightTime / 90f).toDouble()).toFloat()
        mScale = pulse.coerceIn(0.85f, 1.25f)

        // Comet spark trail along the rising arc.
        if (trailSystem != null && trailTimer >= 42L) {
            trailSystem.oneShot(mX + mWidth / 2f, mY + mHeight / 2f, trailCount)
            trailTimer = 0L
        }

        if (speedY >= 0f) {
            explode()
            speedX = 0f
            speedY = 0f
            pop = true
        }
    }

    private fun updateShape(elapsedMillis: Long) {
        if (pop) {
            mScale += scaleSpeed * elapsedMillis
            mAlpha += alphaSpeed * elapsedMillis
            if (mScale <= 0f || mAlpha <= 0f) {
                removeFromGame()
            }
        }
    }

    private fun explode() {
        val cx = mX + mWidth / 2f
        val cy = mY + mHeight / 2f
        mScale = 1.45f
        fireworkSystem.oneShot(cx, cy, fireworkCount)
        scoreEffect.activate(cx, cy)
        repeat(3) {
            gameEvent(MyGameEvent.BUBBLE_POP)
        }
        mGame.soundManager.playSound(MySoundEvent.BUBBLE_POP)
    }

    fun interface BonusTimeEndListener {
        fun onBonusTimeEnd()
    }

    companion object {
        internal const val FIREWORK_PARTICLES = 36
        internal const val TRAIL_PARTICLES = 2
    }
}
