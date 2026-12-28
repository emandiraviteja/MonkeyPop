package com.ravlal.monkeypop.game.counter.target

import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.event.GameEvent

class CollectTargetCounter(game: Game) : TargetCounter(game) {

    private val level = game.level as com.ravlal.monkeypop.game.level.MyLevel

    private val targetText = "/$target"

    override fun isTargetReach(): Boolean = points >= target

    override fun onStart() {
        points = level.mCollected.coerceIn(0, target)
        hudState.updateTarget("$points$targetText")
    }

    override fun onUpdate(elapsedMillis: Long) {
        val synced = level.mCollected.coerceIn(0, target)
        if (synced != points) {
            points = synced
            hudState.updateTarget("$points$targetText")
            if (isTargetReach()) targetHaveReached = true
        }
        super.onUpdate(elapsedMillis)
    }

    override fun onDrawUI() {
        hudState.updateTarget("$points$targetText")
    }

    override fun onGameEvent(gameEvents: GameEvent) {
        super.onGameEvent(gameEvents)
        if (gameEvents as MyGameEvent == MyGameEvent.COLLECT_ITEM) {
            points = (points + 1).coerceAtMost(target)
            level.mCollected = points
            hudState.updateTarget("$points$targetText")
            if (isTargetReach()) {
                targetHaveReached = true
            }
        }
    }
}
