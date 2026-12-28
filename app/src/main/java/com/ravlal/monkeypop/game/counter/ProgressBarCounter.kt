package com.ravlal.monkeypop.game.counter

import com.ravlal.monkeypop.ui.state.GameHudState
import com.ravlal.monkeypop.game.MyGame
import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.UIGameObject
import com.ravlal.ravlal_gameengine.event.GameEvent

class ProgressBarCounter(game: Game) : UIGameObject(game) {

    private val level: MyLevel = game.level as MyLevel
    private val hudState: GameHudState = (game as MyGame).hudState
    private val initialMoves: Int = (if (level.mLevelType?.hasDoubleShooter == true) level.mPlayer.length / 2 else level.mPlayer.length)
        .coerceAtLeast(level.mMove)
        .coerceAtLeast(1)
    private val pointFactor: Float = 10000f / (initialMoves * 40f)

    private var points = 0
    private var currentStar = 0

    override fun onStart() {
        points = (level.mScore.coerceAtLeast(0) * pointFactor).toInt().coerceAtLeast(0)
        currentStar = when {
            points >= STAR3_THRESHOLD -> 3
            points >= STAR2_THRESHOLD -> 2
            points >= STAR1_THRESHOLD -> 1
            else -> 0
        }
        level.mStar = maxOf(level.mStar, currentStar)
        for (star in 1..currentStar) hudState.markStarAchieved(star)
        drawUI()
    }

    override fun onUpdate(elapsedMillis: Long) {
        when {
            points >= STAR1_THRESHOLD && currentStar < 1 -> {
                level.mStar = 1
                currentStar = 1
                hudState.markStarAchieved(1)
                mGame.soundManager.playSound(MySoundEvent.ADD_STAR)
            }
            points >= STAR2_THRESHOLD && currentStar < 2 -> {
                level.mStar = 2
                currentStar = 2
                hudState.markStarAchieved(2)
                mGame.soundManager.playSound(MySoundEvent.ADD_STAR)
            }
            points >= STAR3_THRESHOLD && currentStar < 3 -> {
                level.mStar = 3
                currentStar = 3
                hudState.markStarAchieved(3)
                mGame.soundManager.playSound(MySoundEvent.ADD_STAR)
                removeFromGame()
            }
        }
    }

    override fun onDrawUI() {
        hudState.updateProgress(points)
    }

    override fun onGameEvent(gameEvents: GameEvent) {
        if (gameEvents == MyGameEvent.BUBBLE_POP) {
            points += (pointFactor * POINTS_GAINED_PER_BUBBLE).toInt()
            drawUI()
        }
    }

    companion object {
        private const val POINTS_GAINED_PER_BUBBLE = 10
        private const val STAR1_THRESHOLD = 2800
        private const val STAR2_THRESHOLD = 7200
        private const val STAR3_THRESHOLD = 10000
    }
}
