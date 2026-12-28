package com.ravlal.monkeypop.game.bubble

import kotlin.math.abs
import kotlin.random.Random

/** Tuning parameters for a [com.ravlal.monkeypop.game.level.LevelType.SPREADING_SAP] level. */
data class SapConfig(
    val seedCount: Int,
    val pocketCount: Int,
    val spreadInterval: Int,
    val maxRatio: Float
)

/**
 * Pure, deterministic rules for Honey Spread / Sap levels (L125–L150).
 * Kept free of Android framework dependencies so every fairness guardrail is unit-tested.
 */
object SapRules {
    const val FIRST_LEVEL = 125
    const val LAST_LEVEL = 150

    fun configForLevel(levelNumber: Int): SapConfig = when {
        levelNumber <= 127 -> SapConfig(seedCount = 2, pocketCount = 1, spreadInterval = 3, maxRatio = 0.24f)
        levelNumber <= 130 -> SapConfig(seedCount = 3, pocketCount = 1, spreadInterval = 3, maxRatio = 0.26f)
        levelNumber <= 135 -> SapConfig(seedCount = 3, pocketCount = 2, spreadInterval = 2, maxRatio = 0.30f)
        levelNumber <= 140 -> SapConfig(seedCount = 4, pocketCount = 2, spreadInterval = 2, maxRatio = 0.32f)
        levelNumber <= 145 -> SapConfig(seedCount = 5, pocketCount = 2, spreadInterval = 2, maxRatio = 0.35f)
        levelNumber <= 149 -> SapConfig(seedCount = 6, pocketCount = 2, spreadInterval = 2, maxRatio = 0.38f)
        else -> SapConfig(seedCount = 6, pocketCount = 2, spreadInterval = 2, maxRatio = 0.40f)
    }

    /** True when another sap cell is allowed to spread under the board ratio cap. */
    fun canSpreadMore(sapCount: Int, totalNormalCount: Int, config: SapConfig): Boolean {
        if (sapCount <= 0 || totalNormalCount <= 0) return false
        val maxAllowed = (totalNormalCount * config.maxRatio).toInt().coerceAtLeast(config.seedCount)
        return sapCount < maxAllowed
    }

    /** True when active sap should pulse/wobble to warn the player of an imminent spread. */
    fun isWarning(
        sapCount: Int,
        totalNormalCount: Int,
        nonPopStreak: Int,
        config: SapConfig
    ): Boolean = canSpreadMore(sapCount, totalNormalCount, config) &&
        config.spreadInterval >= 1 &&
        nonPopStreak == config.spreadInterval - 1

    /**
     * Picks starting sap cells grouped into [SapConfig.pocketCount] connected pockets near
     * banana items while guaranteeing every color keeps at least one un-sapped bubble.
     */
    fun <T : Any, C : Any> selectSeeds(
        candidates: List<T>,
        config: SapConfig,
        seed: Long,
        rowOf: (T) -> Int,
        colOf: (T) -> Int,
        colorOf: (T) -> C,
        neighbors: (T) -> Iterable<T>,
        nearObjective: (T) -> Boolean
    ): List<T> {
        if (candidates.isEmpty() || config.seedCount <= 0) return emptyList()
        val rng = Random(seed)
        val remainingByColor = HashMap<C, Int>()
        for (c in candidates) {
            val color = colorOf(c)
            remainingByColor[color] = (remainingByColor[color] ?: 0) + 1
        }
        val candidateSet = candidates.toHashSet()
        val chosen = ArrayList<T>()
        val chosenSet = HashSet<T>()

        fun canCoat(cell: T): Boolean {
            if (cell !in candidateSet || cell in chosenSet) return false
            val color = colorOf(cell)
            return (remainingByColor[color] ?: 0) > 1
        }

        fun coat(cell: T) {
            chosen.add(cell)
            chosenSet.add(cell)
            val color = colorOf(cell)
            remainingByColor[color] = (remainingByColor[color] ?: 1) - 1
        }

        // Pre-compute scores once so TimSort always sees a transitive comparator.
        val scored = candidates.map { cell ->
            val r = rowOf(cell)
            val c = colOf(cell)
            val objectiveBonus = if (nearObjective(cell)) 40 else 0
            val interiorBonus = if (c in 2..8) 18 else 0
            val rowBonus = if (r in 1..5) 14 else 0
            cell to (objectiveBonus + interiorBonus + rowBonus + rng.nextInt(12))
        }.sortedByDescending { it.second }.map { it.first }

        val anchors = ArrayList<T>()
        if (config.pocketCount <= 1) {
            scored.firstOrNull(::canCoat)?.let {
                coat(it)
                anchors.add(it)
            }
        } else {
            // Left pocket anchor + right pocket anchor for two-front strategy.
            val leftPool = scored.filter { colOf(it) <= 4 }
            val rightPool = scored.filter { colOf(it) >= 6 }
            leftPool.firstOrNull(::canCoat)?.let {
                coat(it)
                anchors.add(it)
            }
            rightPool.firstOrNull { candidate ->
                canCoat(candidate) && anchors.none {
                    abs(rowOf(it) - rowOf(candidate)) + abs(colOf(it) - colOf(candidate)) < 3
                }
            }?.let {
                coat(it)
                anchors.add(it)
            }
            if (anchors.size < config.pocketCount) {
                scored.firstOrNull { candidate ->
                    canCoat(candidate) && anchors.none {
                        abs(rowOf(it) - rowOf(candidate)) + abs(colOf(it) - colOf(candidate)) < 2
                    }
                }?.let {
                    coat(it)
                    anchors.add(it)
                }
            }
        }

        // Grow pockets organically outward from the anchors.
        var round = 0
        while (chosen.size < config.seedCount && round < config.seedCount * 3) {
            val anchor = anchors.getOrNull(round % anchors.size.coerceAtLeast(1))
            val frontier = (if (anchor != null) {
                chosen.filter { c -> abs(colOf(c) - colOf(anchor)) <= 3 }
            } else chosen).flatMap { neighbors(it) }.distinct().filter(::canCoat)
            val next = frontier.map { cell ->
                cell to ((if (nearObjective(cell)) 30 else 0) + rng.nextInt(20))
            }.maxByOrNull { it.second }?.first ?: scored.firstOrNull(::canCoat) ?: break
            coat(next)
            round++
        }
        return chosen
    }

    /**
     * Picks one `(sourceSapCell, targetNormalCell)` pair for honey spread.
     * Enforces [SapConfig.maxRatio] and never coats the last un-sapped bubble of any color.
     */
    fun <T : Any, C : Any> pickSpreadTarget(
        sapCells: List<T>,
        normalCells: List<T>,
        config: SapConfig,
        rng: Random,
        isEligibleTarget: (T) -> Boolean,
        colorOf: (T) -> C,
        neighbors: (T) -> Iterable<T>,
        rowOf: (T) -> Int,
        nearObjective: (T) -> Boolean
    ): Pair<T, T>? {
        if (!canSpreadMore(sapCells.size, normalCells.size, config)) return null
        val unsappedByColor = HashMap<C, Int>()
        for (cell in normalCells) {
            if (isEligibleTarget(cell)) {
                val color = colorOf(cell)
                unsappedByColor[color] = (unsappedByColor[color] ?: 0) + 1
            }
        }
        val pairs = ArrayList<Pair<T, T>>()
        for (source in sapCells) {
            for (n in neighbors(source)) {
                if (!isEligibleTarget(n)) continue
                val color = colorOf(n)
                if ((unsappedByColor[color] ?: 0) <= 1) continue
                pairs.add(source to n)
            }
        }
        if (pairs.isEmpty()) return null
        return pairs.maxByOrNull { (_, target) ->
            (if (nearObjective(target)) 25 else 0) +
                rowOf(target) * 3 +
                rng.nextInt(18)
        }
    }
}
