package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.level.MyLevel
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.*
import org.junit.Test
import org.w3c.dom.Element

class MovingBalanceBoardsTest {
    @Test fun combinedBoardsHaveDistinctShapesAndReferenceWinningPaths() {
        val file = listOf(File("src/main/assets/data.xml"), File("app/src/main/assets/data.xml")).first { it.isFile }
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val shapes = mutableSetOf<String>()
        val missing = mutableListOf<Int>()
        for (number in 2081..2160) {
            val element = root.getElementsByTagName("level$number").item(0) as Element
            fun field(name: String) = element.getElementsByTagName(name).item(0).textContent.trim()
            val board = field("bubble").filterNot(Char::isWhitespace)
            val shape = board.map { if (it == '0') '0' else '1' }.joinToString("")
            if (number < 2141) {
                shapes.add(shape)
                continue
            }
            assertEquals("moving_balance", field("level_type"))
            assertTrue("Duplicate shape $number", shapes.add(shape))
            val left = board.chunked(11).sumOf { it.take(5).count { c -> c != '0' } }
            val right = board.chunked(11).sumOf { it.drop(6).count { c -> c != '0' } }
            assertEquals("Initial balance $number", left, right)
            val level = MyLevel(number).apply {
                mLevelType = LevelType.MOVING_BALANCE
                mBubble = board
                mTarget = field("target").toInt()
                mPlayer = field("player")
                mMove = mPlayer.length
            }
            if (BalancePathSolver.solve(level, 24) == null) missing.add(number)
        }
        assertTrue("No reference paths: $missing", missing.isEmpty())
    }
}
