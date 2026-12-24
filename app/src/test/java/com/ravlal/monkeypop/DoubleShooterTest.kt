package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.player.BubbleQueue
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class DoubleShooterTest {
    @Test fun authoredBoardsHaveUniqueLayoutsAndCompletePairs() {
        val file = listOf(File("src/main/assets/data.xml"), File("app/src/main/assets/data.xml")).first { it.isFile }
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val shapes = mutableSetOf<String>()
        for (level in 1..5) {
            val element = root.getElementsByTagName("level$level").item(0) as Element
            assertEquals("pop", element.getElementsByTagName("level_type").item(0).textContent.trim())
        }
        for (level in 2021..2080) {
            val element = root.getElementsByTagName("level$level").item(0) as Element
            fun field(name: String) = element.getElementsByTagName(name).item(0).textContent.trim()
            val rows = field("bubble").split(Regex("\\s+"))
            val board = rows.joinToString("")
            val shots = field("player")
            assertEquals("double_shooter", field("level_type"))
            if (level >= 2051) {
                assertEquals("30", field("time_limit"))
                assertTrue(field("aim_percent").toInt() <= 20)
            }
            assertTrue(rows.all { it.length == 11 } && board.all { it in "0rybgpk" })
            assertEquals(board.count { it != '0' }, field("target").toInt())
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
