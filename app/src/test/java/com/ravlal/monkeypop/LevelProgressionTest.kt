package com.ravlal.monkeypop

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class LevelProgressionTest {
    @Test fun authoredLevelsHaveValidBoardsAndObjectives() {
        val asset = listOf(File("src/main/assets/data.xml"), File("app/src/main/assets/data.xml")).first { it.isFile }
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(asset).documentElement
        val levels = (0 until root.childNodes.length).mapNotNull { root.childNodes.item(it) as? Element }
        assertTrue(levels.isNotEmpty())
        for ((index, element) in levels.withIndex()) {
            val level = index + 1
            assertEquals("level$level", element.tagName)
            fun field(name: String) = element.getElementsByTagName(name).item(0)?.textContent?.trim().orEmpty()
            val type = field("level_type")
            val board = field("bubble").filterNot(Char::isWhitespace)
            val queue = field("player")
            val colors = "rybgpk"
            assertTrue("Level $level width", board.isNotEmpty() && board.length % 11 == 0)
            assertTrue("Level $level symbols", board.all { it in "0rybgpkxXoOBRYGPK+zZ" })
            assertTrue("Level $level queue", queue.isNotEmpty() && queue.all { it in colors && it in board })
            val target = if (type == "key_collection") {
                board.count { it != '0' }
            } else if (type in setOf("collect", "collect_gate_timed", "spreading_sap")) {
                board.count { it == 'x' } + 5 * board.count { it == 'X' }
            } else board.count { it in colors }
            assertEquals("Level $level target", target, field("target").toInt())
            assertTrue("Level $level target must be positive", target > 0)
        }
    }
}
