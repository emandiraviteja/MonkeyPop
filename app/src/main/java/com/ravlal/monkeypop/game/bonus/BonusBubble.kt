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
    sharedFireworkCount: Int? = null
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
        .setDurationPerParticle(400)
        .setSpeedAngle(2000f, 2000f)
        .setInitialRotation(0, 360)
        .setRotationSpeed(-720f, 720f)
        .setAlpha(255f, 0f, 200)
        .setScale(1f, 0f, 200)
        .setLayer(Layer.EFFECT_LAYER)
    private val scoreEffect = ScoreEffect(game, bubbleColor.bonusScoreDrawableId)

    private val minSpeedX = -mPixelFactor * 1000 / 1000f
    private val maxSpeedX = mPixelFactor * 1000 / 1000f
    private val minSpeedY = -mPixelFactor * 9000 / 1000f
    private val maxSpeedY = -mPixelFactor * 6000 / 1000f
    private val scaleSpeed = -2 / 1000f
    private val alphaSpeed = -500 / 1000f
    private val gravity = mPixelFactor * 10 / 1000f

    private var speedX = 0f
    private var speedY = 0f
    private var pop = false
    private var bonusTimeEndListener: BonusTimeEndListener? = null

    init {
        mLayer = Layer.BUBBLE_LAYER
    }

    fun setBonusTimeEndListener(listener: BonusTimeEndListener?) {
        bonusTimeEndListener = listener
    }

    fun activate(x: Float, y: Float) {
        mX = x - mWidth / 2f
        mY = y - mHeight / 2f
        speedX = mGame.random.nextFloat() * (maxSpeedX - minSpeedX) + minSpeedX
        speedY = mGame.random.nextFloat() * (maxSpeedY - minSpeedY) + minSpeedY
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
        mX += speedX * elapsedMillis
        mY += speedY * elapsedMillis
        speedY += gravity * elapsedMillis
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
            if (mScale <= 0f) {
                removeFromGame()
            }
        }
    }

    private fun explode() {
        fireworkSystem.oneShot(mX + mWidth / 2f, mY + mHeight / 2f, fireworkCount)
        scoreEffect.activate(mX + mWidth / 2f, mY + mHeight / 2f)
        repeat(3) {
            gameEvent(MyGameEvent.BUBBLE_POP)
        }
        mGame.soundManager.playSound(MySoundEvent.BUBBLE_POP)
    }

    fun interface BonusTimeEndListener {
        fun onBonusTimeEnd()
    }

    companion object {
        internal const val FIREWORK_PARTICLES = 30
    }
}
