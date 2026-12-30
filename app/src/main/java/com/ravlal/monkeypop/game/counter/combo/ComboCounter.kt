package com.ravlal.monkeypop.game.counter.combo

import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Event
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Parameter
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.GameObject
import com.ravlal.ravlal_gameengine.event.GameEvent

class ComboCounter(game: Game) : GameObject(game) {

    private val comboText = ComboText(game)
    private var consecutiveHits = 0
    private var totalTime = 0L
    private var comboHaveChanged = false

    override fun onStart() {
        consecutiveHits = 0
        totalTime = 0L
    }

    override fun onUpdate(elapsedMillis: Long) {
        if (comboHaveChanged) {
            totalTime += elapsedMillis
            if (totalTime >= 500L) {
                val combo = getCombo()
                AnalyticsTracker.log(
                    Event.COMBO_TRIGGERED,
                    mapOf(
                        Parameter.COMBO_SIZE to consecutiveHits,
                        Parameter.RESULT to combo.name.lowercase(),
                        Parameter.LEVEL to mGame.level.mLevel,
                    )
                )
                comboText.activate(combo)
                (mGame as? com.ravlal.monkeypop.game.MyGame)?.gameController?.recordMissionCombo()
                comboHaveChanged = false
                consecutiveHits = 0
                totalTime = 0L
            }
        }
    }

    private fun getCombo(): Combo = when {
        consecutiveHits >= COMBO_WONDERFUL -> {
            gameEvent(MyGameEvent.EMIT_CONFETTI)
            Combo.WONDERFUL
        }
        consecutiveHits >= COMBO_GOOD -> Combo.GOOD
        else -> Combo.WOW
    }

    override fun onGameEvent(gameEvents: GameEvent) {
        when (gameEvents as MyGameEvent) {
            MyGameEvent.BUBBLE_POP -> consecutiveHits++
            MyGameEvent.BUBBLE_CONSUMED, MyGameEvent.BOOSTER_CONSUMED -> {
                if (consecutiveHits < COMBO_WOW) {
                    consecutiveHits = 0
                } else {
                    comboHaveChanged = true
                }
            }
            MyGameEvent.GAME_WIN -> removeFromGame()
            MyGameEvent.GAME_OVER -> {
                // Keep ComboCounter attached across recoverable extra-move/extra-time offers.
                consecutiveHits = 0
                comboHaveChanged = false
                totalTime = 0L
            }
            else -> Unit
        }
    }

    companion object {
        private const val COMBO_WOW = 15
        private const val COMBO_GOOD = 25
        private const val COMBO_WONDERFUL = 30
    }
}
