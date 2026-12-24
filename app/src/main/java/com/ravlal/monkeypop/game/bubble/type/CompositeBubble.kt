package com.ravlal.monkeypop.game.bubble.type

import com.ravlal.monkeypop.game.bubble.Bubble
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.ravlal_gameengine.Game

open class CompositeBubble(game: Game, bubbleColor: BubbleColor, maxDimensionPx: Int = 0) : Bubble(game, bubbleColor, maxDimensionPx) {

    private val mDummyBubbles: MutableList<DummyBubble> = ArrayList()

    protected fun addDummyBubble(dummyBubble: DummyBubble) {
        dummyBubble.mTargetBubble = this
        mDummyBubbles.add(dummyBubble)
    }

    protected fun clearDummyBubble() {
        for (d in mDummyBubbles) {
            d.setBubbleColor(BubbleColor.BLANK)
            d.mTargetBubble = null
        }
    }
}
