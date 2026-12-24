package com.ravlal.monkeypop.game.counter.target

import com.ravlal.monkeypop.ui.state.GameHudState
import com.ravlal.monkeypop.game.MyGame
import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.UIGameObject
import com.ravlal.ravlal_gameengine.event.GameEvent

abstract class TargetCounter protected constructor(game: Game) : UIGameObject(game) {

    protected val hudState: GameHudState = (game as MyGame).hudState
    protected val target: Int = (game.level as MyLevel).mTarget

    protected var points: Int = 0
    protected var targetHaveReached: Boolean = false
    private var moveHaveChanged: Boolean = false

    protected abstract fun isTargetReach(): Boolean

    override fun onStart() {
        drawUI()
    }

    override fun onUpdate(elapsedMillis: Long) {
        if (targetHaveReached) {
            gameEvent(MyGameEvent.GAME_WIN)
            removeFromGame()
            return
        }
        if (moveHaveChanged) {
            if ((mGame.level as MyLevel).mMove <= 0 && !isTargetReach()) {
                gameEvent(MyGameEvent.GAME_OVER)
            }
            moveHaveChanged = false
        }
    }

    override fun onGameEvent(gameEvents: GameEvent) {
        if (gameEvents as MyGameEvent == MyGameEvent.BUBBLE_CONSUMED) {
            moveHaveChanged = true
        }
    }
}
