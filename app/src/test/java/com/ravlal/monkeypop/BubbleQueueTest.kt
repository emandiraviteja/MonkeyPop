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

    @Test
    fun switchingAlwaysSwapsWhenTwoBubblesAreAvailable() {
        val queue = BubbleQueue("rb".toCharArray())
        assertEquals(BubbleColor.RED, queue.getBubble())
        assertEquals(BubbleColor.BLUE, queue.getNextBubble())
        assertEquals(true, queue.switchBubble())
        assertEquals(BubbleColor.BLUE, queue.getBubble())
        assertEquals(BubbleColor.RED, queue.getNextBubble())
        queue.popBubble()
        assertEquals(false, queue.switchBubble())
    }

    @Test
    fun staticQueueRefreshReplacesMissingBoardColors() {
        val queue = BubbleQueue("rby".toCharArray())
        queue.refreshLauncher(setOf(BubbleColor.GREEN, BubbleColor.PURPLE))
        assertEquals(true, queue.getBubble() in setOf(BubbleColor.GREEN, BubbleColor.PURPLE))
        assertEquals(true, queue.getNextBubble() in setOf(BubbleColor.GREEN, BubbleColor.PURPLE))
        assertEquals(true, queue.getBubble() != queue.getNextBubble())
    }

    @Test
    fun tryRestoreRejectsCorruptQueueCheckpointWithoutThrowing() {
        val colors = BubbleColor.entries.take(6)
        val board = com.ravlal.monkeypop.game.bubble.BoardSnapshot(
            intArrayOf(5, 5, 0, 0, 0, 0),
            intArrayOf(1, 1, 0, 0, 0, 0),
            intArrayOf(2, 2, 0, 0, 0, 0),
            intArrayOf(0, 0, 0, 0, 0, 0),
            10, 4
        )
        val provider = com.ravlal.monkeypop.game.player.SmartBallProvider(10, 1, colors) { board }
        val queue = BubbleQueue("rr".toCharArray(), provider)
        val before = queue.getBubble()
        val corrupt = queue.checkpoint().copy(colors = listOf(99, 0))
        assertEquals(false, queue.tryRestore(corrupt))
        assertEquals(before, queue.getBubble())
    }

    @Test
    fun trimToMaxKeepsQueueSyncedAfterBombPenalty() {
        val staticQueue = BubbleQueue("rbygp".toCharArray())
        staticQueue.trimToMax(2)
        assertEquals(2, staticQueue.remainingCount())
        assertEquals(true, staticQueue.hasBubble())
        staticQueue.trimToMax(0)
        assertEquals(0, staticQueue.remainingCount())
        assertEquals(false, staticQueue.hasBubble())

        val colors = BubbleColor.entries.take(6)
        val board = com.ravlal.monkeypop.game.bubble.BoardSnapshot(
            intArrayOf(5, 5, 0, 0, 0, 0),
            intArrayOf(1, 1, 0, 0, 0, 0),
            intArrayOf(2, 2, 0, 0, 0, 0),
            intArrayOf(0, 0, 0, 0, 0, 0),
            10, 4
        )
        val provider = com.ravlal.monkeypop.game.player.SmartBallProvider(10, 1, colors) { board }
        val smartQueue = BubbleQueue("rbygp".toCharArray(), provider)
        smartQueue.getNextBubble() // fill both visible slots
        smartQueue.trimToMax(1)
        assertEquals(1, smartQueue.remainingCount())
        assertEquals(null, smartQueue.getNextBubble())
        smartQueue.trimToMax(0)
        assertEquals(0, smartQueue.remainingCount())
        assertEquals(false, smartQueue.hasBubble())
    }
}
