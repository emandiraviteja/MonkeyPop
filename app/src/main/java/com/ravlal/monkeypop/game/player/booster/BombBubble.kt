package com.ravlal.monkeypop.game.player.booster

import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.Layer
import com.ravlal.monkeypop.game.MyGame
import com.ravlal.monkeypop.game.bubble.Bubble
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.game.bubble.BubbleResolution
import com.ravlal.monkeypop.game.bubble.BubbleSystem
import com.ravlal.monkeypop.game.player.dot.BombDotSystem
import com.ravlal.monkeypop.game.player.dot.DotSystem
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.particles.ParticleSystem

class BombBubble(bubbleSystem: BubbleSystem, game: Game) :
    BoosterBubble(bubbleSystem, game, R.drawable.bomb_bubble) {

    private val mTrailParticleSystem: ParticleSystem =
        ParticleSystem(game, R.drawable.sparkle, 50)
            .setDurationPerParticle(300)
            .setEmissionRate(ParticleSystem.RATE_HIGH)
            .setAccelerationX(-2f, 2f)
            .setInitialRotation(0, 360)
            .setRotationSpeed(-720f, 720f)
            .setAlpha(255f, 0f)
            .setScale(2f, 4f)
            .setLayer(mLayer - 1)
    private val mSparkleParticleSystem: ParticleSystem =
        ParticleSystem(game, R.drawable.bomb_particle, 10)
            .setDurationPerParticle(400)
            .setSpeedX(-1000f, 1000f)
            .setSpeedY(-1000f, 1000f)
            .setInitialRotation(0, 360)
            .setRotationSpeed(-720f, 720f)
            .setAlpha(255f, 0f)
            .setScale(1f, 0.5f)
            .setLayer(mLayer - 1)
    private val mExplosionParticleSystem: ParticleSystem =
        ParticleSystem(game, R.drawable.white_particle, EXPLOSION_PARTICLES)
            .setDurationPerParticle(600)
            .setSpeedAngle(-2500f, 2500f)
            .setAccelerationY(1f)
            .setInitialRotation(0, 360)
            .setRotationSpeed(-720f, 720f)
            .setAlpha(255f, 0f, 200)
            .setScale(1f, 0f, 200)
            .setLayer(Layer.EFFECT_LAYER)
    private val mExplosionEffect: ParticleSystem =
        ParticleSystem(game, R.drawable.circle_light, 1)
            .setDurationPerParticle(400)
            .setAlpha(255f, 0f)
            .setScale(1f, 6f, 100)
            .setLayer(Layer.EFFECT_LAYER)

    init {
        mPlayerBubbleBg.setSpriteBitmap(R.drawable.bomb_bubble_bg)
    }

    override fun createDotSystem(): DotSystem = BombDotSystem(this, mGame)

    override fun onStart() {
        super.onStart()
        mTrailParticleSystem.addToGame()
        mSparkleParticleSystem.addToGame()
        mSparkleParticleSystem.setEmissionPosition(mX + mWidth / 2f, mY + mHeight / 2f)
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

    override fun onBubbleShoot() {
        super.onBubbleShoot()
        mTrailParticleSystem.emit()
    }

    override fun onBubbleHit(bubble: Bubble) {
        if (!mConsume) {
            val newBubble = mBubbleSystem.getCollidedBubble(this, bubble) ?: bubble
            val blasted = bfs(newBubble)
            val cx = mX + mWidth / 2f
            val cy = mY + mHeight / 2f
            mExplosionParticleSystem.oneShot(cx, cy, EXPLOSION_PARTICLES)
            mExplosionEffect.oneShot(cx, cy, 1)
            mGame.soundManager.playSound(MySoundEvent.BOMB_EXPLODE)
            (mGame as? MyGame)?.comboJuice?.onBombBlast(blasted, cx, cy)
            reset()
        }
    }

    private fun bfs(root: Bubble): Int {
        val blast = BubbleResolution.connectedDepths(
            root = root,
            neighbors = { it.mEdges.filterNotNull() },
            canTraverse = { true },
            maxDepth = BOMB_RADIUS
        )
        var count = 0
        for ((b, depth) in blast) {
            if (b.mBubbleColor == BubbleColor.BLANK) b.mDepth = -1
            else {
                b.mDepth = depth
                b.popBubble()
                count++
            }
        }
        return count
    }

    override fun onBubbleReset() {
        super.onBubbleReset()
        mTrailParticleSystem.stopEmit()
        mSparkleParticleSystem.stopEmit()
    }

    companion object {
        private const val EXPLOSION_PARTICLES = 30
        private const val BOMB_RADIUS = 2
    }
}
