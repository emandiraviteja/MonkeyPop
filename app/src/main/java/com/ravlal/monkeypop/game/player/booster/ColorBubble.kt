package com.ravlal.monkeypop.game.player.booster

import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.Layer
import com.ravlal.monkeypop.game.bubble.Bubble
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.game.bubble.BubbleSystem
import com.ravlal.monkeypop.game.player.dot.DotSystem
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.particles.ParticleSystem
import java.util.LinkedList
import java.util.Queue

class ColorBubble(bubbleSystem: BubbleSystem, game: Game) :
    BoosterBubble(bubbleSystem, game, R.drawable.color_bubble) {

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
        ParticleSystem(game, R.drawable.white_particle, 10)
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

    init {
        mDotSystem.setDotBitmap(R.drawable.dot_white)
    }

    override fun createDotSystem(): DotSystem = DotSystem(this, mGame)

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
            val newBubble = mBubbleSystem.getCollidedBubble(this, bubble) ?: return
            for (b in newBubble.mEdges) {
                if (b != null && isColoredBubble(b)) {
                    bfs(b, b.mBubbleColor)
                }
            }
            newBubble.checkLockedBubble()
            newBubble.checkObstacleBubble()
            mExplosionParticleSystem.oneShot(
                mX + mWidth / 2f,
                mY + mHeight / 2f,
                EXPLOSION_PARTICLES
            )
            mGame.soundManager.playSound(MySoundEvent.BOMB_EXPLODE)
            reset()
        }
    }

    fun isColoredBubble(bubble: Bubble): Boolean {
        return bubble.mBubbleColor == BubbleColor.BLUE ||
            bubble.mBubbleColor == BubbleColor.RED ||
            bubble.mBubbleColor == BubbleColor.YELLOW ||
            bubble.mBubbleColor == BubbleColor.GREEN ||
            bubble.mBubbleColor == BubbleColor.PURPLE ||
            bubble.mBubbleColor == BubbleColor.PINK
    }

    private fun bfs(root: Bubble, color: BubbleColor) {
        val removedList = ArrayList<Bubble>()
        val queue: Queue<Bubble> = LinkedList()
        root.mDepth = 0
        queue.offer(root)

        while (queue.isNotEmpty()) {
            val currentBubble = queue.poll() ?: continue
            removedList.add(currentBubble)
            for (b in currentBubble.mEdges) {
                if (b != null && b.mDepth == -1 && b.mBubbleColor == color) {
                    b.mDepth = currentBubble.mDepth + 1
                    queue.offer(b)
                }
            }
        }

        for (b in removedList) {
            b.popBubble()
        }
        removedList.clear()
    }

    override fun onBubbleReset() {
        super.onBubbleReset()
        mTrailParticleSystem.stopEmit()
        mSparkleParticleSystem.stopEmit()
    }

    companion object {
        private const val EXPLOSION_PARTICLES = 30
    }
}
