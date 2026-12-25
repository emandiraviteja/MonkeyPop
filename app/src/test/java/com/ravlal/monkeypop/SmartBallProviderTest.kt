package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.bubble.BoardSnapshot
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.game.player.BubbleQueue
import com.ravlal.monkeypop.game.player.SmartBallProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartBallProviderTest {
    private val colors = BubbleColor.entries.take(6)
    private fun board(red: Int = 12, blue: Int = 9, green: Int = 6) = BoardSnapshot(
        intArrayOf(blue, red, 0, green, 0, 0),
        intArrayOf(2, 3, 0, 1, 0, 0),
        intArrayOf(4, 5, 0, 2, 0, 0),
        intArrayOf(0, 1, 0, 0, 0, 0),
        red + blue + green, 7
    )

    @Test fun visibleBallsNeverChangeWhenBoardChanges() {
        var live = board()
        val provider = SmartBallProvider(101, 42, colors) { live }
        val queue = BubbleQueue("rrrrrrrr".toCharArray(), provider)
        val loaded = queue.getBubble()
        val preview = queue.getNextBubble()
        live = board(red = 0)
        queue.refreshLauncher()
        assertEquals(loaded, queue.getBubble())
        assertEquals(preview, queue.getNextBubble())
        assertEquals(loaded, queue.popBubble())
        assertEquals(preview, queue.getBubble())
        queue.popBubble()
        assertTrue(queue.getBubble() != BubbleColor.RED)
    }

    @Test fun seededRunsReproduceTheSameSequence() {
        val first = SmartBallProvider(1_000_000, 19, colors) { board() }
        val second = SmartBallProvider(1_000_000, 19, colors) { board() }
        repeat(100) {
            assertEquals(first.select(20), second.select(20))
            first.recordShot(it % 3, 500L)
            second.recordShot(it % 3, 500L)
        }
    }

    @Test fun restoringStrategyCheckpointContinuesExactBallSequence() {
        val original = SmartBallProvider(500, 7, colors) { board() }
        repeat(9) { original.select(20).also { original.recordShot(it.ordinal % 3, 450L) } }
        original.noteNearMiss(BubbleColor.GREEN)
        val restored = SmartBallProvider(500, 7, colors) { board() }
        restored.restore(original.checkpoint())
        repeat(30) { assertEquals(original.select(20), restored.select(20)) }
    }

    @Test fun validColorsRemainPossibleAndWeightsMatchObservedFrequency() {
        val snapshot = board()
        val provider = SmartBallProvider(500, 7, colors) { snapshot }
        val weights = provider.weights(snapshot, 20)
        assertEquals(0.0, weights[BubbleColor.YELLOW.ordinal], 0.0)
        val samples = IntArray(6)
        repeat(20_000) { samples[provider.select(20).ordinal]++ }
        val totalWeight = weights.sum()
        for (color in listOf(BubbleColor.RED, BubbleColor.BLUE, BubbleColor.GREEN)) {
            val expected = weights[color.ordinal] / totalWeight
            val actual = samples[color.ordinal] / 20_000.0
            assertTrue("$color was excluded", samples[color.ordinal] > 0)
            assertTrue("$color probability drifted: $actual vs $expected", kotlin.math.abs(actual - expected) < 0.12)
        }
    }

    @Test fun dynamicQueuePreservesMoveBudgetAndSwitchedColors() {
        val provider = SmartBallProvider(50, 42, colors) { board() }
        val queue = BubbleQueue("rrrr".toCharArray(), provider)
        val preview = queue.getNextBubble()
        queue.switchBubble()
        assertEquals(preview, queue.popBubble())
        repeat(3) { assertTrue(queue.popBubble() != null) }
        assertTrue(!queue.hasBubble())
    }

    @Test fun dynamicQueueNeverFiresAdjacentSameColorWhenAnotherBoardColorExists() {
        val provider = SmartBallProvider(901, 42, colors) { board() }
        val queue = BubbleQueue("r".repeat(120).toCharArray(), provider)
        var previous: BubbleColor? = null
        repeat(100) { turn ->
            if (turn % 2 == 0) queue.switchBubble()
            val fired = queue.popBubble() ?: error("Expected a queued bubble")
            assertTrue("Repeated $fired on turn $turn", fired != previous)
            previous = fired
            queue.refreshLauncher()
        }
    }

    @Test fun twoColorQueueAvoidsRepeatEvenWhenPlayerSwitches() {
        val twoColorBoard = BoardSnapshot(
            intArrayOf(10, 10, 0, 0, 0, 0), intArrayOf(2, 2, 0, 0, 0, 0),
            intArrayOf(4, 4, 0, 0, 0, 0), intArrayOf(0, 0, 0, 0, 0, 0), 20, 5
        )
        val provider = SmartBallProvider(902, 19, colors) { twoColorBoard }
        val queue = BubbleQueue("r".repeat(120).toCharArray(), provider)
        var previous: BubbleColor? = null
        repeat(100) { turn ->
            queue.switchBubble()
            val fired = queue.popBubble() ?: error("Expected a queued bubble")
            assertTrue("Repeated $fired on turn $turn", fired != previous)
            previous = fired
            queue.refreshLauncher()
        }
    }

    @Test fun strugglingPlayerGetsMoreUsefulColorWeight() {
        val struggling = SmartBallProvider(300, 4, colors) { board() }
        val skilled = SmartBallProvider(300, 4, colors) { board() }
        repeat(4) {
            struggling.recordShot(0, 10_000L)
            skilled.recordShot(3, 800L)
        }
        val strugglingWeights = struggling.weights(board(), 5)
        val skilledWeights = skilled.weights(board(), 5)
        assertTrue(strugglingWeights[BubbleColor.RED.ordinal] / strugglingWeights[BubbleColor.GREEN.ordinal] >
            skilledWeights[BubbleColor.RED.ordinal] / skilledWeights[BubbleColor.GREEN.ordinal])
    }

    @Test fun longSessionAvoidsFourSameColorsAndOnlySuppliesBoardColors() {
        val provider = SmartBallProvider(1_000_000, 4, colors) { board() }
        var last: BubbleColor? = null
        var run = 0
        repeat(10_000) {
            val color = provider.select(20)
            assertTrue(color in listOf(BubbleColor.RED, BubbleColor.BLUE, BubbleColor.GREEN))
            run = if (color == last) run + 1 else 1
            assertTrue(run <= 3)
            last = color
        }
    }

    @Test fun purchasedMovesAreQueuedWithoutReplacingVisibleBalls() {
        val provider = SmartBallProvider(2051, 42, colors) { board() }
        val queue = BubbleQueue("rr".toCharArray(), provider)
        val loaded = queue.getBubble()
        val preview = queue.getNextBubble()
        queue.initExtraBubble()
        assertEquals(loaded, queue.getBubble())
        assertEquals(preview, queue.getNextBubble())
        repeat(7) { assertTrue(queue.popBubble() != null) }
        assertTrue(!queue.hasBubble())
    }

    @Test fun nearMissRaisesMatchingColorWeightWithoutGuaranteeingIt() {
        val provider = SmartBallProvider(300, 7, colors) { board() }
        val before = provider.weights(board(), 12)[BubbleColor.RED.ordinal]
        provider.noteNearMiss(BubbleColor.RED)
        val after = provider.weights(board(), 12)[BubbleColor.RED.ordinal]
        assertTrue(after > before)
        assertTrue(provider.weights(board(), 12)[BubbleColor.BLUE.ordinal] > 0.0)
    }
}
