package com.ravlal.monkeypop.game.counter

import com.ravlal.monkeypop.ui.state.GameHudState
import com.ravlal.monkeypop.game.MyGame
import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.UIGameObject
import com.ravlal.ravlal_gameengine.event.GameEvent

class MoveCounter(game: Game) : UIGameObject(game) {

    private val level: MyLevel = game.level as MyLevel
    private val hudState: GameHudState = (game as MyGame).hudState
    override fun onStart() {
        level.mMove = level.mMove.coerceAtLeast(0)
        drawUI()
    }

    override fun onUpdate(elapsedMillis: Long) = Unit

    override fun onDrawUI() {
        hudState.updateMoves(level.mMove)
    }

    override fun onGameEvent(gameEvents: GameEvent) {
        when (gameEvents as MyGameEvent) {
            MyGameEvent.BUBBLE_SHOT -> {
                level.mMove = (level.mMove - 1).coerceAtLeast(0)
                drawUI()
            }
            MyGameEvent.ADD_EXTRA_MOVE -> {
                level.mMove = (level.mMove.toLong() + EXTRA_MOVES).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                drawUI()
            }
            MyGameEvent.BUBBLE_RETURNED -> {
                level.mMove = (level.mMove.toLong() + 1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                drawUI()
            }
            else -> Unit
        }
    }

    companion object {
        private const val EXTRA_MOVES = com.ravlal.monkeypop.data.local.UserProfileEntity.EXTRA_MOVES_COUNT
    }
}
