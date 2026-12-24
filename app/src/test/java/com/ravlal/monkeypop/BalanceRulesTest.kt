package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.level.BalanceRules
import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.level.MyLevel
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class BalanceRulesTest {
    @Test fun thresholdsAreSymmetric() {
        assertFalse(BalanceRules.isWarning(20, 21, 4))
        assertTrue(BalanceRules.isWarning(20, 22, 4))
        assertFalse(BalanceRules.isLost(20, 23, 4))
        assertTrue(BalanceRules.isLost(20, 24, 4))
        assertFalse(BalanceRules.isLost(20, 22, 3))
        assertTrue(BalanceRules.isLost(23, 20, 3))
        assertFalse(BalanceRules.isLost(0, 0, 3))
    }

    @Test fun authoredBoardsHaveReferenceWinningPaths() {
        val file = listOf(File("src/main/assets/data.xml"), File("app/src/main/assets/data.xml")).first { it.isFile }
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val shapes = mutableSetOf<String>()
        val missing = mutableListOf<Int>()
        for (number in 2081..2110) {
            val element = root.getElementsByTagName("level$number").item(0) as Element
            fun field(name: String) = element.getElementsByTagName(name).item(0).textContent.trim()
            val board = field("bubble").filterNot(Char::isWhitespace)
            val type = if (number <= 2090) LevelType.BALANCE_SCALES else LevelType.BALANCE_SCALES_TIGHT
            assertEquals(if (number <= 2090) "balance_scales" else "balance_scales_tight", field("level_type"))
            assertEquals(board.count { it != '0' }, field("target").toInt())
            assertTrue(board.length % 11 == 0 && board.all { it in "0rybgpk" })
            assertTrue(shapes.add(board.map { if (it == '0') '0' else '1' }.joinToString("")))
            val left = board.chunked(11).sumOf { it.take(5).count { c -> c != '0' } }
            val right = board.chunked(11).sumOf { it.drop(6).count { c -> c != '0' } }
            assertEquals(left, right)
            val level = MyLevel(number).apply {
                mLevelType = type
                mBubble = board
                mTarget = field("target").toInt()
                mPlayer = field("player")
                mMove = mPlayer.length
            }
            if (BalancePathSolver.solve(level, 24) == null) missing.add(number)
        }
        assertTrue("No reference winning path: $missing", missing.isEmpty())
    }
}
