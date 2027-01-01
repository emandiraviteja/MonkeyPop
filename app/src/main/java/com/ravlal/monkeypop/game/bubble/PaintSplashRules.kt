package com.ravlal.monkeypop.game.bubble

import kotlin.math.abs

/**
 * Deterministic placement and splash rules for Paint Splash levels (even levels 152–200).
 * Paint bubbles splash their color onto all 6 adjacent normal colored bubbles when popped,
 * turning scattered clusters into juicy combo opportunities.
 */
object PaintSplashRules {
    enum class Pattern {
        CENTER_BLOOM,
        SIDE_BRUSHES,
        DIAGONAL_SPLASH,
        CROWN_DRIPS,
        RAINBOW_BURST
    }

    /** Scales smoothly from 3 Paint bubbles on L152 up to 7 on the L200 finale. */
    fun paintCountForLevel(levelNumber: Int): Int = when {
        levelNumber <= 160 -> 3
        levelNumber <= 172 -> 4
        levelNumber <= 184 -> 5
        levelNumber <= 196 -> 6
        else -> 7
    }

    fun patternForLevel(levelNumber: Int): Pattern {
        if (levelNumber == 200) return Pattern.RAINBOW_BURST
        val entries = Pattern.entries
        return entries[((levelNumber / 2) % entries.size).coerceAtLeast(0)]
    }

    /**
     * Picks up to [count] spread-out normal colored cells so each splash covers fresh neighbors
     * instead of stacking two Paint bubbles right on top of each other.
     */
    fun <T : Any> selectPainters(
        candidates: List<T>,
        levelNumber: Int,
        rowOf: (T) -> Int,
        colOf: (T) -> Int,
        count: Int = paintCountForLevel(levelNumber)
    ): List<T> {
        if (candidates.isEmpty() || count <= 0) return emptyList()
        val maxRow = candidates.maxOf(rowOf)
        val minRow = candidates.minOf(rowOf)
        val midRow = (minRow + maxRow) / 2
        val pattern = patternForLevel(levelNumber)
        val desired = count.coerceAtMost((candidates.size * 0.25f).toInt().coerceAtLeast(1))

        val scored = candidates.map { cell ->
            val r = rowOf(cell)
            val c = colOf(cell)
            val centerDist = abs(c - 5)
            val score = when (pattern) {
                Pattern.CENTER_BLOOM ->
                    // Central accessible core so players quickly see a big splash.
                    100 - centerDist * 14 - abs(r - midRow) * 10
                Pattern.SIDE_BRUSHES ->
                    // Left & right brush accents in the middle/lower half.
                    centerDist * 16 + (if (r >= midRow - 1) 25 else 0) - abs(r - midRow) * 6
                Pattern.DIAGONAL_SPLASH ->
                    // Flowing diagonal streak across the board.
                    100 - abs(r - (minRow + (c * (maxRow - minRow).coerceAtLeast(1)) / 10)) * 20
                Pattern.CROWN_DRIPS ->
                    // Accessible lower-mid row accents framing the upper crown.
                    (if (r >= midRow) 65 else 25) - abs(r - (maxRow - 2)) * 12 - (centerDist % 2) * 8
                Pattern.RAINBOW_BURST ->
                    // Wide balanced spread across the L200 finale board.
                    80 - abs(r - midRow) * 8 - abs(centerDist - 2) * 10
            }
            Triple(cell, score, -(r * 100 + abs(c - 5) * 10 + c))
        }.sortedWith(compareByDescending<Triple<T, Int, Int>> { it.second }.thenByDescending { it.third })

        // Prefer non-adjacent picks first so every splash reaches distinct neighbors.
        val chosen = ArrayList<T>(desired)
        for ((cell, _, _) in scored) {
            if (chosen.size >= desired) break
            val r = rowOf(cell)
            val c = colOf(cell)
            val tooClose = chosen.any { existing ->
                val er = rowOf(existing)
                val ec = colOf(existing)
                abs(r - er) <= 1 && abs(c - ec) <= 1
            }
            if (!tooClose) chosen.add(cell)
        }
        // Top up from remaining highest-scoring cells if the board is tight.
        if (chosen.size < desired) {
            for ((cell, _, _) in scored) {
                if (chosen.size >= desired) break
                if (cell !in chosen) chosen.add(cell)
            }
        }
        return chosen
    }
}
