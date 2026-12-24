package com.ravlal.monkeypop.game.counter.target

import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.event.GameEvent

class CollectTargetCounter(game: Game) : TargetCounter(game) {

    private val targetText = "/$target"

    override fun isTargetReach(): Boolean = points >= target

    override fun onStart() {
        points = 0
        super.onStart()
    }

    override fun onDrawUI() {
        hudState.updateTarget("$points$targetText")
    }

    override fun onGameEvent(gameEvents: GameEvent) {
        super.onGameEvent(gameEvents)
        if (gameEvents as MyGameEvent == MyGameEvent.COLLECT_ITEM) {
            points = (points + 1).coerceAtMost(target)
            drawUI()
            if (isTargetReach()) {
                targetHaveReached = true
            }
        }
    }
}
