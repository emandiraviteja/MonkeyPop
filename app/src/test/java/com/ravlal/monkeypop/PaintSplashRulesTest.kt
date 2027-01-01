package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.bubble.Bubble
import com.ravlal.monkeypop.game.bubble.PaintSplashRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaintSplashRulesTest {
    private data class Cell(val row: Int, val col: Int)

    @Test
    fun paintCountsRampSmoothlyToLevel200Finale() {
        assertEquals(3, PaintSplashRules.paintCountForLevel(152))
        assertTrue(PaintSplashRules.paintCountForLevel(160) <= PaintSplashRules.paintCountForLevel(172))
        assertTrue(PaintSplashRules.paintCountForLevel(172) <= PaintSplashRules.paintCountForLevel(184))
        assertTrue(PaintSplashRules.paintCountForLevel(184) <= PaintSplashRules.paintCountForLevel(196))
        assertEquals(7, PaintSplashRules.paintCountForLevel(200))
        assertEquals(PaintSplashRules.Pattern.RAINBOW_BURST, PaintSplashRules.patternForLevel(200))
    }

    @Test
    fun selectPaintersWorksCleanlyAcrossEvenLevels152To200() {
        val cells = (0 until 12).flatMap { r -> (0 until 11).map { c -> Cell(r, c) } }
        for (level in 152..200 step 2) {
            val selected = PaintSplashRules.selectPainters(
                candidates = cells,
                levelNumber = level,
                rowOf = { it.row },
                colOf = { it.col }
            )
            assertEquals("Level $level paint count", PaintSplashRules.paintCountForLevel(level), selected.size)
            assertEquals("Duplicate paint cell in level $level", selected.size, selected.toSet().size)
        }
    }

    @Test
    fun selectPaintersRespectsCapOnTinyBoards() {
        val cells = listOf(Cell(0, 0), Cell(0, 1), Cell(0, 2), Cell(1, 0))
        val selected = PaintSplashRules.selectPainters(
            candidates = cells,
            levelNumber = 200,
            rowOf = { it.row },
            colOf = { it.col }
        )
        assertTrue("Should cap paint bubbles on tiny board", selected.size in 1..2)
    }

    @Test
    fun evenLevels152To200AreSplashPaintWithValidPopTargets() {
        val byNumber = LevelCatalogTestLoader.loadAll().associateBy { it.number }
        val normalColors = setOf('r', 'y', 'b', 'g', 'p', 'k')
        for (n in 152..200 step 2) {
            val raw = byNumber.getValue(n)
            assertEquals("L$n should be splash_paint", "splash_paint", raw.levelType)
            assertTrue("L$n should not contain banana items", raw.board.none { it == 'x' || it == 'X' || it == '+' })
            assertEquals(
                "L$n target should match normal bubbles",
                raw.board.count { it in normalColors },
                raw.target
            )
            assertTrue("L$n shooter colors must exist on board", raw.player.all { it in raw.board && it in normalColors })
        }
    }

    @Test
    fun paintCheckpointFlagRoundTripsAlongsideOtherFlags() {
        val flags = Bubble.encodeNormalCheckpointFlags(
            hasSap = true,
            hasIceShell = true,
            isChameleon = true,
            bombTimer = 5,
            hasPaintSplash = true
        )
        assertTrue(flags and Bubble.SAP_CHECKPOINT_FLAG != 0)
        assertTrue(flags and Bubble.ICE_CHECKPOINT_FLAG != 0)
        assertTrue(flags and Bubble.PAINT_CHECKPOINT_FLAG != 0)
        assertTrue(Bubble.decodeChameleonCheckpointFlag(flags))
        assertEquals(5, Bubble.decodeBombTimerCheckpointFlag(flags))

        val plain = Bubble.encodeNormalCheckpointFlags(false, false, false, -1)
        assertEquals(0, plain and Bubble.PAINT_CHECKPOINT_FLAG)
    }
}
