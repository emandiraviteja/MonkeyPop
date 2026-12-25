package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.game.player.BubbleQueue
import org.junit.Assert.assertEquals
import org.junit.Test

class BubbleQueueTest {
    @Test
    fun returningAnUnattachedShotRestoresItBeforeTheNextBubble() {
        val queue = BubbleQueue("rb".toCharArray())
        val shot = queue.popBubble()!!
        queue.returnBubble(shot)
        assertEquals(BubbleColor.RED, queue.popBubble())
        assertEquals(BubbleColor.BLUE, queue.popBubble())
    }

    @Test
    fun repeatedSwitchesFireTheDisplayedColor() {
        val queue = BubbleQueue("rby".toCharArray())
        queue.refreshLauncher()
        repeat(11) {
            val preview = queue.getNextBubble()
            queue.switchBubble()
            queue.refreshLauncher()
            assertEquals(preview, queue.getBubble())
        }
        val displayed = queue.getBubble()
        assertEquals(displayed, queue.popBubble())
    }
}
