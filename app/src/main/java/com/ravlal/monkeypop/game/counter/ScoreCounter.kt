package com.ravlal.monkeypop.game.counter

import com.ravlal.monkeypop.ui.state.GameHudState
import com.ravlal.monkeypop.game.MyGame
import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.UIGameObject
import com.ravlal.ravlal_gameengine.event.GameEvent

class ScoreCounter(game: Game) : UIGameObject(game) {

    private val level: MyLevel = game.level as MyLevel
    private val hudState: GameHudState = (game as MyGame).hudState
    private var points = 0

    override fun onStart() {
        points = level.mScore.coerceAtLeast(0)
        drawUI()
    }

    override fun onUpdate(elapsedMillis: Long) = Unit

    override fun onDrawUI() {
        hudState.updateScore(points)
    }

    override fun onGameEvent(gameEvents: GameEvent) {
        if (gameEvents == MyGameEvent.BUBBLE_POP || gameEvents == MyGameEvent.CHALLENGE_COMPLETED) {
            points = minOf(
                Int.MAX_VALUE.toLong(),
                points.toLong() + if (gameEvents == MyGameEvent.CHALLENGE_COMPLETED) 100 else POINTS_GAINED_PER_BUBBLE
            ).toInt()
            level.mScore = points
            drawUI()
        }
    }

    companion object {
        private const val POINTS_GAINED_PER_BUBBLE = 10
    }
}
