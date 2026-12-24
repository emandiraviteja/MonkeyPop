package com.ravlal.monkeypop.game.bonus

import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.GameObject

class BonusSystem(game: Game) : GameObject(game), BonusBubble.BonusTimeEndListener {

    private val startX = game.screenWidth / 2f
    private val startY = game.screenHeight * 4 / 5f - game.pixelFactor * 300
    private val bonusBubbles = mutableListOf<BonusBubble>()
    private var totalTime = 0L

    fun addBonusBubble(bubbleColor: BubbleColor) {
        bonusBubbles.add(BonusBubble(mGame, bubbleColor))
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
