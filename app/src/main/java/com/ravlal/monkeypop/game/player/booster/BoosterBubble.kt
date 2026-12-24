package com.ravlal.monkeypop.game.player.booster

import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.monkeypop.game.bubble.BubbleSystem
import com.ravlal.monkeypop.game.player.PlayerBubble
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game

abstract class BoosterBubble protected constructor(
    bubbleSystem: BubbleSystem,
    game: Game,
    drawableId: Int
) : PlayerBubble(bubbleSystem, game, drawableId) {

    protected var mConsume: Boolean = false

    override fun onStart() {
        super.onStart()
        mConsume = false
        gameEvent(MyGameEvent.BOOSTER_ADDED)
        mGame.soundManager.playSound(MySoundEvent.ADD_BOOSTER)
    }

    override fun onRemove() {
        super.onRemove()
        if (mConsume) {
            gameEvent(MyGameEvent.BOOSTER_CONSUMED)
        } else {
            gameEvent(MyGameEvent.BOOSTER_REMOVED)
        }
    }

    override fun onBubbleShoot() {
        gameEvent(MyGameEvent.BOOSTER_SHOT)
        mGame.soundManager.playSound(MySoundEvent.BUBBLE_SHOOT)
    }

    override fun onBubbleSwitch() {}

    override fun onBubbleReset() {
        if (mConsume) return
        mConsume = true
        mBubbleSystem.popFloater()
        mBubbleSystem.shiftBubble()
        removeFromGame()
    }
}
