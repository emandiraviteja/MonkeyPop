package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.bubble.SapConfig
import com.ravlal.monkeypop.game.bubble.SapRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SapRulesTest {
    private data class Cell(val row: Int, val col: Int, val color: Char, val nearBanana: Boolean = false)

    @Test
    fun configRampsGraduallyAcrossLevels125To150() {
        val c125 = SapRules.configForLevel(125)
        val c130 = SapRules.configForLevel(130)
        val c135 = SapRules.configForLevel(135)
        val c145 = SapRules.configForLevel(145)
        val c150 = SapRules.configForLevel(150)

        assertTrue(c125.seedCount <= c130.seedCount)
        assertTrue(c130.seedCount <= c135.seedCount)
        assertTrue(c135.seedCount <= c145.seedCount)
        assertTrue(c145.seedCount <= c150.seedCount)

        assertEquals(1, c125.pocketCount)
        assertEquals(3, c125.spreadInterval)
        assertEquals(2, c135.pocketCount)
        assertEquals(2, c135.spreadInterval)
        assertEquals(2, c150.pocketCount)
        assertEquals(2, c150.spreadInterval)
        assertTrue(c125.maxRatio < c150.maxRatio)
    }

    @Test
    fun selectSeedsNeverCoatsLastBubbleOfAnyColor() {
        val cells = listOf(
            Cell(2, 3, 'r', nearBanana = true), // only red bubble!
            Cell(2, 4, 'g', nearBanana = true),
            Cell(2, 5, 'g', nearBanana = true),
            Cell(2, 6, 'b', nearBanana = true),
            Cell(2, 7, 'b', nearBanana = true)
        )
        val config = SapConfig(seedCount = 4, pocketCount = 1, spreadInterval = 3, maxRatio = 0.8f)
        val seeds = SapRules.selectSeeds(
            candidates = cells,
            config = config,
            seed = 42L,
            rowOf = { it.row },
            colOf = { it.col },
            colorOf = { it.color },
            neighbors = { c -> cells.filter { it != c && it.row == c.row && kotlin.math.abs(it.col - c.col) == 1 } },
            nearObjective = { it.nearBanana }
        )
        assertTrue("Red must stay un-sapped because it is unique", seeds.none { it.color == 'r' })
        assertTrue("At least one green must stay un-sapped", cells.count { it.color == 'g' && it !in seeds } >= 1)
        assertTrue("At least one blue must stay un-sapped", cells.count { it.color == 'b' && it !in seeds } >= 1)
    }

    @Test
    fun selectSeedsSplitsIntoTwoPocketsWhenConfigured() {
        val cells = (0..10).map { col ->
            Cell(3, col, if (col % 2 == 0) 'r' else 'b', nearBanana = col in 3..7)
        }
        val config = SapConfig(seedCount = 4, pocketCount = 2, spreadInterval = 2, maxRatio = 0.5f)
        val seeds = SapRules.selectSeeds(
            candidates = cells,
            config = config,
            seed = 99L,
            rowOf = { it.row },
            colOf = { it.col },
            colorOf = { it.color },
            neighbors = { c -> cells.filter { it != c && kotlin.math.abs(it.col - c.col) == 1 } },
            nearObjective = { it.nearBanana }
        )
        assertEquals(4, seeds.size)
        assertTrue("Expected left pocket seed", seeds.any { it.col <= 4 })
        assertTrue("Expected right pocket seed", seeds.any { it.col >= 6 })
    }

    @Test
    fun pickSpreadTargetEnforcesRatioCapAndColorFairness() {
        val sap = Cell(2, 4, 'g')
        val uniqueRed = Cell(2, 5, 'r')
        val spareGreen = Cell(3, 4, 'g')
        val anotherGreen = Cell(3, 5, 'g')
        val normal = listOf(sap, uniqueRed, spareGreen, anotherGreen)

        val looseConfig = SapConfig(seedCount = 1, pocketCount = 1, spreadInterval = 2, maxRatio = 0.75f)
        val picked = SapRules.pickSpreadTarget(
            sapCells = listOf(sap),
            normalCells = normal,
            config = looseConfig,
            rng = Random(7L),
            isEligibleTarget = { it != sap },
            colorOf = { it.color },
            neighbors = { listOf(uniqueRed, spareGreen) },
            rowOf = { it.row },
            nearObjective = { false }
        )
        assertNotNull(picked)
        assertEquals(spareGreen, picked!!.second)

        val cappedConfig = SapConfig(seedCount = 1, pocketCount = 1, spreadInterval = 2, maxRatio = 0.25f)
        val capped = SapRules.pickSpreadTarget(
            sapCells = listOf(sap),
            normalCells = normal,
            config = cappedConfig,
            rng = Random(7L),
            isEligibleTarget = { it != sap },
            colorOf = { it.color },
            neighbors = { listOf(spareGreen) },
            rowOf = { it.row },
            nearObjective = { false }
        )
        assertNull("Should stop spreading once cap is reached", capped)
    }

    @Test
    fun warningTriggersOnlyOneShotBeforeSpreadAndBelowCap() {
        val config = SapConfig(seedCount = 2, pocketCount = 1, spreadInterval = 3, maxRatio = 0.5f)
        assertFalse(SapRules.isWarning(sapCount = 2, totalNormalCount = 20, nonPopStreak = 0, config = config))
        assertFalse(SapRules.isWarning(sapCount = 2, totalNormalCount = 20, nonPopStreak = 1, config = config))
        assertTrue(SapRules.isWarning(sapCount = 2, totalNormalCount = 20, nonPopStreak = 2, config = config))
        assertFalse(
            "No warning when cap is already reached",
            SapRules.isWarning(sapCount = 10, totalNormalCount = 20, nonPopStreak = 2, config = config)
        )
        assertFalse(
            "No warning when all sap is cleared",
            SapRules.isWarning(sapCount = 0, totalNormalCount = 20, nonPopStreak = 2, config = config)
        )
    }

    @Test
    fun selectSeedsHandlesFullBoardWithoutComparatorViolation() {
        val colors = listOf('r', 'y', 'b', 'g', 'p')
        val cells = (0 until 9).flatMap { r ->
            (0 until 11).map { c ->
                Cell(r, c, colors[(r * 3 + c) % colors.size], nearBanana = r in 2..5 && c in 3..7)
            }
        }
        for (level in SapRules.FIRST_LEVEL..SapRules.LAST_LEVEL) {
            val config = SapRules.configForLevel(level)
            val seeds = SapRules.selectSeeds(
                candidates = cells,
                config = config,
                seed = level * 53L + 17L,
                rowOf = { it.row },
                colOf = { it.col },
                colorOf = { it.color },
                neighbors = { cell ->
                    cells.filter { it != cell && kotlin.math.abs(it.row - cell.row) <= 1 && kotlin.math.abs(it.col - cell.col) <= 1 }
                },
                nearObjective = { it.nearBanana }
            )
            assertEquals("Level $level seed count", config.seedCount, seeds.size)
        }
    }
}
