package com.ravlal.monkeypop.game.bonus

import com.ravlal.monkeypop.game.Layer
import com.ravlal.monkeypop.game.MyGame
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
    private val trailBurstCount: Int =
        DevicePerformanceMonitor.scaleParticles(BonusBubble.TRAIL_PARTICLES, game).coerceAtLeast(1)
    // Share at most one particle pool per color instead of allocating a full pool per leftover shot.
    private val sharedFireworkSystems = HashMap<BubbleColor, ParticleSystem>()
    private val sharedTrailSystems = HashMap<BubbleColor, ParticleSystem>()
    private var totalTime = 0L
    private var launchIndex = 0
    private var launchIntervalMs = 110L
    private var winDialogSent = false

    fun addBonusBubble(bubbleColor: BubbleColor) {
        val system = sharedFireworkSystems.getOrPut(bubbleColor) {
            ParticleSystem(mGame, bubbleColor.fireworkDrawableId, fireworkBurstCount * 3)
                .setDurationPerParticle(480)
                .setSpeedAngle(2400f, 2400f)
                .setInitialRotation(0, 360)
                .setRotationSpeed(-840f, 840f)
                .setAlpha(255f, 0f, 220)
                .setScale(1.15f, 0f, 220)
                .setLayer(Layer.EFFECT_LAYER)
        }
        val trail = sharedTrailSystems.getOrPut(bubbleColor) {
            ParticleSystem(mGame, bubbleColor.fireworkDrawableId, trailBurstCount * 6)
                .setDurationPerParticle(220)
                .setSpeedAngle(350f, 350f)
                .setInitialRotation(0, 360)
                .setRotationSpeed(-360f, 360f)
                .setAlpha(180f, 0f, 90)
                .setScale(0.45f, 0f, 90)
                .setLayer(Layer.EFFECT_LAYER)
        }
        bonusBubbles.add(BonusBubble(mGame, bubbleColor, system, fireworkBurstCount, trail, trailBurstCount))
    }

    override fun onStart() {
        winDialogSent = false
        launchIndex = 0
        totalTime = 0L
        if (bonusBubbles.isEmpty()) {
            finishWinCelebration()
            removeFromGame()
            return
        }

        // Respect reduced motion: award leftover shots immediately without flying arcs.
        val reducedMotion = (mGame as? MyGame)?.hudState?.effectiveReducedMotion == true
        if (reducedMotion) {
            bonusBubbles.forEach {
                gameEvent(MyGameEvent.BUBBLE_SHOT)
                repeat(3) { gameEvent(MyGameEvent.BUBBLE_POP) }
            }
            bonusBubbles.clear()
            finishWinCelebration()
            removeFromGame()
            return
        }

        // Keep total celebration punchy even when finishing with 15+ leftover moves.
        launchIntervalMs = when {
            bonusBubbles.size >= 13 -> 70L
            bonusBubbles.size >= 7 -> 95L
            else -> 130L
        }
        bonusBubbles.last().setBonusTimeEndListener(this)
        // Fire the first bonus shot immediately so there is zero dead pause.
        addOneBonusBubble()
    }

    override fun onUpdate(elapsedMillis: Long) {
        totalTime += elapsedMillis
        if (totalTime >= launchIntervalMs) {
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
        // Alternating left / center / right fan spread for richer firework arcs.
        val fanSlot = (launchIndex % 3) - 1 // -1, 0, +1
        val spreadX = mGame.pixelFactor * 90f * fanSlot
        launchIndex++
        bonusBubble.activate(startX + spreadX, startY, fanSlot.toFloat())
        gameEvent(MyGameEvent.BUBBLE_SHOT)
        mGame.soundManager.playSound(MySoundEvent.BUBBLE_HIT)
    }

    override fun onBonusTimeEnd() {
        finishWinCelebration()
    }

    private fun finishWinCelebration() {
        if (winDialogSent) return
        winDialogSent = true
        gameEvent(MyGameEvent.SHOW_WIN_DIALOG)
    }
}
