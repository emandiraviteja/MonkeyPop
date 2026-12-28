package com.ravlal.monkeypop.game.bubble

import kotlin.math.abs

/**
 * Pure, deterministic placement rules for frosted Ice Shell levels (L16–L100).
 * Generates visually pleasing, symmetric bands/clusters that scale smoothly from
 * gentle intros (3–4 shells) to fortress finales (16 shells on L100).
 */
object IceShellRules {
    enum class Pattern {
        BOTTOM_RIM,
        SIDE_PILLARS,
        CENTER_SHIELD,
        CHEVRON_BAND,
        FORTRESS_WALL
    }

    fun shellCountForLevel(levelNumber: Int): Int = when {
        levelNumber <= 20 -> 3 + ((levelNumber - 16).coerceAtLeast(0) / 3) // 3..4
        levelNumber <= 30 -> 5 + ((levelNumber - 21) / 3)                   // 5..8
        levelNumber <= 50 -> 6 + ((levelNumber - 31) / 5)                   // 6..10
        levelNumber <= 75 -> 8 + ((levelNumber - 51) / 6)                   // 8..12
        levelNumber <= 99 -> 10 + ((levelNumber - 76) / 6)                  // 10..14
        else -> 16                                                          // L100 finale
    }

    fun patternForLevel(levelNumber: Int): Pattern {
        if (levelNumber == 100) return Pattern.FORTRESS_WALL
        val entries = Pattern.entries
        return entries[(levelNumber / 2) % entries.size]
    }

    /**
     * Picks up to [count] normal bubble cells in a crisp, readable pattern while guaranteeing
     * every pattern works cleanly on any board height/shape (zero crashes or comparator issues).
     */
    fun <T : Any> selectShells(
        candidates: List<T>,
        levelNumber: Int,
        rowOf: (T) -> Int,
        colOf: (T) -> Int,
        count: Int = shellCountForLevel(levelNumber)
    ): List<T> {
        if (candidates.isEmpty() || count <= 0) return emptyList()
        val maxRow = candidates.maxOf(rowOf)
        val minRow = candidates.minOf(rowOf)
        val midRow = (minRow + maxRow) / 2
        val pattern = patternForLevel(levelNumber)
        val desired = count.coerceAtMost((candidates.size * 0.45f).toInt().coerceAtLeast(1))

        val scored = candidates.map { cell ->
            val r = rowOf(cell)
            val c = colOf(cell)
            val centerDist = abs(c - 5)
            val score = when (pattern) {
                Pattern.BOTTOM_RIM ->
                    // Accessible lower rim so early players immediately experience cracking ice.
                    (r - minRow) * 20 - centerDist * 3
                Pattern.SIDE_PILLARS ->
                    // Left & right frosted wings framing the center corridor.
                    centerDist * 18 + (if (r in (minRow + 1)..maxRow) 25 else 0) - abs(r - midRow) * 4
                Pattern.CENTER_SHIELD ->
                    // Protective diamond shield right in the heart of the board.
                    100 - centerDist * 18 - abs(r - midRow) * 14
                Pattern.CHEVRON_BAND ->
                    // V-shaped frosted stripe pointing toward the launcher.
                    100 - abs((r - (minRow + 1)) - (centerDist / 1)) * 22 - centerDist * 2
                Pattern.FORTRESS_WALL ->
                    // Full lower barrier + central guard rows for boss/climax levels.
                    (if (r >= midRow && r <= maxRow - 1) 70 else 20) + (if (r == midRow) 25 else 0) - centerDist * 2
            }
            // Deterministic symmetric tie-breaker (zero randomness inside comparator).
            Triple(cell, score, -(r * 100 + abs(c - 5) * 10 + c))
        }.sortedWith(compareByDescending<Triple<T, Int, Int>> { it.second }.thenByDescending { it.third })

        return scored.take(desired).map { it.first }
    }
}
