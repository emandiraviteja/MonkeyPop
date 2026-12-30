package com.ravlal.monkeypop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelProgressionTest {
    @Test fun authoredLevelsHaveValidBoardsAndObjectives() {
        val levels = LevelCatalogTestLoader.loadJsonOnly()
        assertTrue(levels.isNotEmpty())
        for ((index, raw) in levels.withIndex()) {
            val level = index + 1
            assertEquals("Contiguous level numbering", level, raw.number)
            val type = raw.levelType
            val board = raw.board
            val queue = raw.player
            val colors = "rybgpk"
            assertTrue("Level $level width", board.isNotEmpty() && board.length % 11 == 0)
            assertTrue("Level $level symbols", board.all { it in "0rybgpkxXoOBRYGPK+zZ" })
            assertTrue("Level $level queue", queue.isNotEmpty() && queue.all { it in colors && it in board })
            val target = if (type == "key_collection") {
                board.count { it != '0' }
            } else if (type in setOf("collect", "collect_gate_timed", "spreading_sap")) {
                board.count { it == 'x' } + 5 * board.count { it == 'X' }
            } else board.count { it in colors }
            assertEquals("Level $level target", target, raw.target)
            assertTrue("Level $level target must be positive", target > 0)
        }
    }
}
