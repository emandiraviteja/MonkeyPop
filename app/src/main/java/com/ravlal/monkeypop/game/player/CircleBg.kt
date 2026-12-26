package com.ravlal.monkeypop.game.player

import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.bubble.BubbleSystem
import com.ravlal.monkeypop.game.Layer
import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.sprite.Sprite
import com.ravlal.ravlal_gameengine.event.GameEvent

class CircleBg(game: Game, private val bubbles: BubbleSystem) : Sprite(game, R.drawable.player_circle, 512) {

    private val mRotationSpeed: Float = -50f / 1000f

    init {
        mLayer = Layer.BACKGROUND_LAYER
    }

    private var lastSyncedHeight = 0

    override fun onStart() {
        lastSyncedHeight = mGame.screenHeight
        mX = bubbles.launcherX - mWidth / 2f
        mY = mGame.screenHeight * 4f / 5f - mHeight / 2f
    }

    override fun onUpdate(elapsedMillis: Long) {
        if (bubbles.isMovingLauncher || mGame.screenHeight != lastSyncedHeight) {
            lastSyncedHeight = mGame.screenHeight
            mX = bubbles.launcherX - mWidth / 2f
            mY = mGame.screenHeight * 4f / 5f - mHeight / 2f
        }
        mRotation += mRotationSpeed * elapsedMillis
    }

    override fun onGameEvent(gameEvent: GameEvent) {
        if (gameEvent == MyGameEvent.SHOW_WIN_DIALOG) {
            removeFromGame()
        }
    }
}
