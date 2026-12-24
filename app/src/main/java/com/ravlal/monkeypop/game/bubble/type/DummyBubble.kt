package com.ravlal.monkeypop.game.bubble.type

import com.ravlal.monkeypop.game.bubble.Bubble
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.ravlal_gameengine.Game

class DummyBubble(game: Game) : Bubble(game, BubbleColor.DUMMY) {

    @JvmField
    var mTargetBubble: Bubble? = null

    override fun popBubble() {
        val target = mTargetBubble
        if (target != null) {
            target.popBubble()
        } else {
            super.popBubble()
        }
    }

    override fun popFloater() {
        if (mTargetBubble != null) {
            return
        }
        super.popFloater()
    }
}
