package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.level.MyLevel
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.w3c.dom.Element

class MovingLauncherBoardsTest {
    @Test fun authoredBoardsHaveReferenceWinningPaths() {
        val file = listOf(File("src/main/assets/data.xml"), File("app/src/main/assets/data.xml")).first { it.isFile }
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val shapes = mutableSetOf<String>()
        val missing = mutableListOf<Int>()
        for (number in 2111..2140) {
            val element = root.getElementsByTagName("level$number").item(0) as Element
            fun field(name: String) = element.getElementsByTagName(name).item(0).textContent.trim()
            org.junit.Assert.assertEquals("moving_launcher", field("level_type"))
            val shape = field("bubble").filterNot(Char::isWhitespace).map { if (it == '0') '0' else '1' }.joinToString("")
            org.junit.Assert.assertTrue("Duplicate shape $number", shapes.add(shape))
            val level = MyLevel(number).apply {
                mLevelType = LevelType.MOVING_LAUNCHER
                mBubble = field("bubble").filterNot(Char::isWhitespace)
                mTarget = field("target").toInt()
                mPlayer = field("player")
                mMove = mPlayer.length
            }
            if (BalancePathSolver.solve(level, 24) == null) missing.add(number)
        }
        org.junit.Assert.assertTrue("No reference paths: $missing", missing.isEmpty())
    }
}
