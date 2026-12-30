package com.ravlal.monkeypop.game.bonus

import com.ravlal.monkeypop.game.Layer
import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.GameObject
import com.ravlal.ravlal_gameengine.entity.particles.ParticleSystem

class BonusSystem(game: Game) : GameObject(game), BonusBubble.BonusTimeEndListener {

    private val startX = game.screenWidth / 2f
    private val startY = game.screenHeight * 4 / 5f - game.pixelFactor * 300
    private val bonusBubbles = mutableListOf<BonusBubble>()
    private val fireworkBurstCount: Int =
        DevicePerformanceMonitor.scaleParticles(BonusBubble.FIREWORK_PARTICLES, game)
    // Share at most one particle pool per color instead of allocating a full pool per leftover shot.
    private val sharedFireworkSystems = HashMap<BubbleColor, ParticleSystem>()
    private var totalTime = 0L

    fun addBonusBubble(bubbleColor: BubbleColor) {
        val system = sharedFireworkSystems.getOrPut(bubbleColor) {
            ParticleSystem(mGame, bubbleColor.fireworkDrawableId, fireworkBurstCount * 2)
                .setDurationPerParticle(400)
                .setSpeedAngle(2000f, 2000f)
                .setInitialRotation(0, 360)
                .setRotationSpeed(-720f, 720f)
                .setAlpha(255f, 0f, 200)
                .setScale(1f, 0f, 200)
                .setLayer(Layer.EFFECT_LAYER)
        }
        bonusBubbles.add(BonusBubble(mGame, bubbleColor, system, fireworkBurstCount))
    }

    override fun onStart() {
        if (bonusBubbles.isNotEmpty()) {
            bonusBubbles.last().setBonusTimeEndListener(this)
        } else {
            gameEvent(MyGameEvent.SHOW_WIN_DIALOG)
            removeFromGame()
        }
    }

    override fun onUpdate(elapsedMillis: Long) {
        totalTime += elapsedMillis
        if (totalTime >= 100L) {
            if (bonusBubbles.isNotEmpty()) {
                addOneBonusBubble()
            } else {
                removeFromGame()
            }
            totalTime = 0L
        }
    }

    private fun addOneBonusBubble() {
        val bonusBubble = bonusBubbles.removeAt(0)
        bonusBubble.activate(startX, startY)
        gameEvent(MyGameEvent.BUBBLE_SHOT)
        mGame.soundManager.playSound(MySoundEvent.BUBBLE_HIT)
    }

    override fun onBonusTimeEnd() {
        gameEvent(MyGameEvent.SHOW_WIN_DIALOG)
    }
}
