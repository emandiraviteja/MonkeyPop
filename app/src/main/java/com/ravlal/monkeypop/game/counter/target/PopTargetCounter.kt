package com.ravlal.monkeypop.game.counter.target

import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.event.GameEvent

class PopTargetCounter(game: Game) : TargetCounter(game) {

    // The board-clear signal is authoritative; event totals can drift when a
    // booster or a multi-bubble pop emits several events in one frame.
    override fun isTargetReach(): Boolean = targetHaveReached

    override fun onStart() {
        val myGame = mGame as? com.ravlal.monkeypop.game.MyGame
        val restoredCount = myGame?.gameController?.remainingBubbleCount()
        points = restoredCount?.coerceAtLeast(0) ?: target
        hudState.updateTarget(points.toString())
    }

    override fun onDrawUI() {
        hudState.updateTarget(points.toString())
    }

    override fun onGameEvent(gameEvents: GameEvent) {
        super.onGameEvent(gameEvents)
        // BubbleSystem publishes one authoritative count after all drops resolve.
        if (gameEvents == MyGameEvent.BOARD_CLEARED) {
            points = 0
            hudState.updateTarget("0")
            targetHaveReached = true
        }
    }
}
