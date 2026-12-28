package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.bubble.IceShellRules
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class IceShellRulesTest {
    private data class Cell(val row: Int, val col: Int)

    @Test
    fun shellCountsRampSmoothlyToLevel100Finale() {
        assertEquals(3, IceShellRules.shellCountForLevel(16))
        assertTrue(IceShellRules.shellCountForLevel(20) <= IceShellRules.shellCountForLevel(30))
        assertTrue(IceShellRules.shellCountForLevel(30) <= IceShellRules.shellCountForLevel(50))
        assertTrue(IceShellRules.shellCountForLevel(50) <= IceShellRules.shellCountForLevel(75))
        assertTrue(IceShellRules.shellCountForLevel(75) <= IceShellRules.shellCountForLevel(99))
        assertEquals(16, IceShellRules.shellCountForLevel(100))
        assertEquals(IceShellRules.Pattern.FORTRESS_WALL, IceShellRules.patternForLevel(100))
    }

    @Test
    fun selectShellsWorksCleanlyAcrossEveryLevel16To100() {
        val cells = (0 until 12).flatMap { r -> (0 until 11).map { c -> Cell(r, c) } }
        for (level in 16..100) {
            val selected = IceShellRules.selectShells(
                candidates = cells,
                levelNumber = level,
                rowOf = { it.row },
                colOf = { it.col }
            )
            val expected = IceShellRules.shellCountForLevel(level)
            assertEquals("Level $level shell count", expected, selected.size)
            assertEquals("Duplicate shell cell in level $level", selected.size, selected.toSet().size)
        }
    }

    @Test
    fun selectShellsRespectsCapOnTinyBoards() {
        val cells = listOf(Cell(0, 0), Cell(0, 1), Cell(0, 2), Cell(1, 0))
        val selected = IceShellRules.selectShells(
            candidates = cells,
            levelNumber = 100,
            rowOf = { it.row },
            colOf = { it.col }
        )
        assertTrue("Should cap shells below half of tiny board", selected.size in 1..2)
    }

    @Test
    fun levels1To100HaveDiverseMechanicsAndUniqueSilhouettes() {
        val file = listOf(File("src/main/assets/data.xml"), File("app/src/main/assets/data.xml"))
            .first(File::isFile)
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val types = HashSet<String>()
        val silhouettes = HashSet<String>()
        for (n in 1..100) {
            val el = root.getElementsByTagName("level$n").item(0) as Element
            fun field(name: String) = el.getElementsByTagName(name).item(0).textContent.trim()
            val t = field("level_type")
            types.add(t)
            val board = field("bubble").filterNot(Char::isWhitespace)
            assertTrue("Unique silhouette for L$n", silhouettes.add(board.map { if (it == '0') '0' else '1' }.joinToString("")))
            assertTrue("Queue colors present on board in L$n", field("player").all { it in board })
        }
        assertTrue("Expected rich variety of level types in L1-100, got $types", types.size >= 6)
        assertTrue("ice_shell missing from L1-100", "ice_shell" in types)
        assertTrue("shifting_hex missing from L1-100", "shifting_hex" in types)
        assertTrue("color_chain missing from L1-100", "color_chain" in types)
    }
}
