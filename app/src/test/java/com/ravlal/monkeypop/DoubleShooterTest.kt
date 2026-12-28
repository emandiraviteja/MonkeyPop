package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.player.BubbleQueue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DoubleShooterTest {
    @Test fun authoredBoardsHaveUniqueLayoutsAndCompletePairs() {
        val byNumber = LevelCatalogTestLoader.loadAll().associateBy { it.number }
        val shapes = mutableSetOf<String>()
        for (level in 1..5) {
            assertEquals("pop", byNumber.getValue(level).levelType)
        }
        for (level in 2021..2080) {
            val raw = byNumber.getValue(level)
            val rows = raw.rows
            val board = raw.board
            val shots = raw.player
            assertEquals("double_shooter", raw.levelType)
            if (level >= 2051) {
                assertEquals(30, raw.timeLimitSeconds)
                assertTrue(raw.aimPercent <= 20)
            }
            assertTrue(rows.all { it.length == 11 } && board.all { it in "0rybgpk" })
            assertEquals(board.count { it != '0' }, raw.target)
            assertTrue(shots.length >= 2 && shots.length % 2 == 0 && shots.all { it in "rybgpk" && it in board })
            assertTrue(shapes.add(board.map { if (it == '0') '0' else '1' }.joinToString("")))
            val queue = BubbleQueue(shots.toCharArray())
            repeat(shots.length / 2) {
                assertNotNull(queue.popBubble())
                assertNotNull(queue.popBubble())
            }
            assertTrue(!queue.hasBubble())
        }
    }
}
