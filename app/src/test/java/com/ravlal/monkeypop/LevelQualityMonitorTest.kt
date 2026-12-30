package com.ravlal.monkeypop

import java.util.ArrayDeque
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Automated pre-release quality monitor across all authored levels in `app/levels/levels_*.json`.
 *
 * Hard-fails on invalid configurations, broken objectives, or impossible structures.
 * Logs diagnostic warnings (exact duplicates, silhouette duplicates, difficulty spikes,
 * and tight move budgets) to stdout for manual review before shipping.
 */
class LevelQualityMonitorTest {

    private val normalColors = setOf('r', 'y', 'b', 'g', 'p', 'k')
    private val allowedSymbols = "0rybgpkxXoOBRYGPK+zZ".toSet()
    private val timedTypes = setOf("timed", "decoy_gate_timed", "collect_gate_timed")
    private val collectTypes = setOf("collect", "collect_gate_timed", "spreading_sap")
    private val doubleShooterTypes = setOf("triple_balance", "double_balance", "double_shooter")
    private val balanceTypes = setOf(
        "triple_balance", "double_balance", "moving_balance",
        "balance_scales", "balance_scales_tight"
    )

    @Test
    fun auditAllAuthoredLevels() {
        val levels = LevelCatalogTestLoader.loadJsonOnly()
        assertTrue("Expected non-empty JSON level catalog", levels.isNotEmpty())

        val hardErrors = ArrayList<String>()
        val exactDuplicates = HashMap<String, MutableList<Int>>()
        val silhouetteDuplicates = HashMap<String, MutableList<Int>>()
        val spikeWarnings = ArrayList<String>()
        val tightMoveWarnings = ArrayList<String>()

        val lastByType = HashMap<String, LevelCatalogTestLoader.RawLevel>()

        for ((index, raw) in levels.withIndex()) {
            val expectedNum = index + 1
            if (raw.number != expectedNum) {
                hardErrors.add("L${raw.number}: expected contiguous level number $expectedNum")
            }

            val type = raw.levelType
            val rows = raw.rows
            val board = raw.board
            val queue = raw.player

            if (rows.isEmpty() || rows.any { it.length != COLS }) {
                hardErrors.add("L${raw.number}: invalid row width (expected $COLS cols)")
                continue
            }
            if (board.any { it !in allowedSymbols }) {
                val bad = board.filter { it !in allowedSymbols }.toSet()
                hardErrors.add("L${raw.number}: unsupported board symbols $bad")
            }
            if (queue.isEmpty() || queue.any { it !in normalColors }) {
                hardErrors.add("L${raw.number}: invalid/empty player queue '$queue'")
            }
            if (raw.aimPercent !in 1..100) {
                hardErrors.add("L${raw.number}: aim_percent ${raw.aimPercent} out of 1..100")
            }
            if (type in timedTypes && raw.timeLimitSeconds <= 0) {
                hardErrors.add("L${raw.number} ($type): missing/non-positive time_limit (${raw.timeLimitSeconds})")
            }
            if (type in doubleShooterTypes && (queue.length < 2 || queue.length % 2 != 0)) {
                hardErrors.add("L${raw.number} ($type): double-shooter queue length ${queue.length} must be even >= 2")
            }

            // Odd-row trailing column must remain '0' on the staggered 11/10 hex grid.
            val oddTrailingNonZero = rows.indices.filter { it % 2 == 1 && rows[it][COLS - 1] != '0' }
            if (oddTrailingNonZero.isNotEmpty()) {
                hardErrors.add("L${raw.number}: non-'0' odd-row col 10 on rows $oddTrailingNonZero")
            }

            // Objective & config invariants.
            when {
                type in collectTypes -> {
                    val expectedTarget = board.count { it == 'x' } + 5 * board.count { it == 'X' }
                    if (raw.target != expectedTarget || raw.target <= 0) {
                        hardErrors.add("L${raw.number} ($type): target ${raw.target} != expected $expectedTarget")
                    }
                    val frame = mutableSetOf<Int>()
                    for (i in board.indices) {
                        if (board[i] != 'X') continue
                        val offset = (i / COLS) % 2 - 1
                        val above = i - COLS + offset
                        val below = i + COLS + offset
                        val ok = (i % COLS in 1..COLS - 2) &&
                            listOf(i - 1, i + 1, above, above + 1, below, below + 1).all {
                                board.getOrNull(it) == '+' && frame.add(it)
                            }
                        if (!ok) hardErrors.add("L${raw.number}: invalid large item 'X' frame at index $i")
                    }
                    if (frame.size != board.count { it == '+' }) {
                        hardErrors.add("L${raw.number}: orphan '+' frame cell(s)")
                    }
                    if (type == "collect_gate_timed" && 'o' !in board) {
                        hardErrors.add("L${raw.number}: collect_gate_timed missing moving gate 'o'")
                    }
                    if (queue.any { it !in board }) {
                        hardErrors.add("L${raw.number}: shooter color missing from board")
                    }
                }
                type == "key_collection" -> {
                    val keys = board.count { it == 'z' }
                    val gates = board.count { it == 'Z' }
                    if (keys <= 0 || gates <= 0) {
                        hardErrors.add("L${raw.number}: key_collection requires keys ($keys) and gates ($gates)")
                    }
                    if (raw.target != board.count { it != '0' }) {
                        hardErrors.add("L${raw.number}: key_collection target ${raw.target} != occupied ${board.count { it != '0' }}")
                    }
                    if (queue.any { it !in board }) {
                        hardErrors.add("L${raw.number}: shooter color missing from board")
                    }
                }
                else -> {
                    val poppable = board.count { it in normalColors }
                    if (poppable <= 0 || raw.target != poppable) {
                        hardErrors.add("L${raw.number} ($type): target ${raw.target} != poppable $poppable")
                    }
                    if (type in balanceTypes) {
                        val left = rows.sumOf { row -> row.take(5).count { it != '0' } }
                        val right = rows.sumOf { row -> row.drop(6).count { it != '0' } }
                        if (left != right) {
                            hardErrors.add("L${raw.number} ($type): unbalanced start ($left vs $right)")
                        }
                    }
                    if (type == "decoy_gate_timed" && 'o' !in board) {
                        hardErrors.add("L${raw.number}: decoy_gate_timed missing moving gate 'o'")
                    }
                    val boardColors = board.filter { it in normalColors }.toSet()
                    if (queue.any { it !in boardColors }) {
                        hardErrors.add("L${raw.number}: shooter queue contains color absent from board")
                    }
                }
            }

            // Hex connectivity check from top row (floating / disconnected structures).
            val floating = countDisconnectedCells(rows, board)
            if (floating > 0) {
                hardErrors.add("L${raw.number} ($type): $floating disconnected cell(s)")
            }

            // Duplicate exact boards & duplicate silhouettes.
            exactDuplicates.getOrPut(board) { mutableListOf() }.add(raw.number)
            val silhouette = board.map { if (it == '0') '0' else '1' }.joinToString("")
            silhouetteDuplicates.getOrPut(silhouette) { mutableListOf() }.add(raw.number)

            // Tight-move impossibility heuristic.
            val distinctColors = board.filter { it in normalColors }.toSet().size
            val occupied = board.count { it != '0' }
            if (queue.length < distinctColors && type !in timedTypes) {
                tightMoveWarnings.add("L${raw.number} ($type): moves=${queue.length} < colors=$distinctColors")
            }

            // Difficulty-spike diagnostic (compare against the previous level of the same mode
            // so breather levels of a different mode don't trigger false spikes).
            val prevSameType = lastByType[type]
            if (prevSameType != null) {
                val prevColors = prevSameType.board.filter { it in normalColors }.toSet().size
                val prevOccupied = prevSameType.board.count { it != '0' }
                val colorJump = distinctColors - prevColors
                val sizeJump = occupied - prevOccupied
                val moveDrop = prevSameType.player.length - queue.length
                if (colorJump >= 2 || (sizeJump >= 30 && moveDrop >= 3)) {
                    spikeWarnings.add(
                        "L${prevSameType.number}->L${raw.number} ($type): colors $prevColors->$distinctColors, " +
                            "cells $prevOccupied->$occupied, moves ${prevSameType.player.length}->${queue.length}"
                    )
                }
            }
            lastByType[type] = raw
        }

        val exactDupGroups = exactDuplicates.values.filter { it.size > 1 }
        val silhouetteDupGroups = silhouetteDuplicates.values.filter { it.size > 1 }

        println("=== LEVEL QUALITY MONITOR — JSON ONLY (${levels.size} shipped levels) ===")
        println("Hard errors: ${hardErrors.size}")
        hardErrors.forEach { println("  [ERROR] $it") }
        println("Exact duplicate board groups: ${exactDupGroups.size}")
        exactDupGroups.take(20).forEach { println("  [EXACT_DUP] $it") }
        println("Duplicate silhouette groups: ${silhouetteDupGroups.size}")
        silhouetteDupGroups.take(30).forEach { println("  [SIL_DUP] $it") }
        println("Tight-move warnings: ${tightMoveWarnings.size}")
        tightMoveWarnings.take(20).forEach { println("  [TIGHT] $it") }
        println("Difficulty-spike warnings: ${spikeWarnings.size}")
        spikeWarnings.take(20).forEach { println("  [SPIKE] $it") }

        assertTrue(
            "Level quality monitor found ${hardErrors.size} hard error(s):\n${hardErrors.joinToString("\n")}",
            hardErrors.isEmpty()
        )
    }

    private fun countDisconnectedCells(rows: List<String>, board: String): Int {
        val occupied = board.indices.filterTo(HashSet()) { board[it] != '0' }
        val reached = HashSet<Int>()
        val queue = ArrayDeque<Int>()
        for (col in 0 until COLS) {
            if (col in occupied && reached.add(col)) queue.add(col)
        }
        while (queue.isNotEmpty()) {
            val idx = queue.removeFirst()
            val row = idx / COLS
            val col = idx % COLS
            val diag = col + if (row % 2 == 0) -1 else 1
            for ((r, c) in listOf(
                row to col - 1, row to col + 1,
                row - 1 to col, row - 1 to diag,
                row + 1 to col, row + 1 to diag
            )) {
                if (r in rows.indices && c in 0 until COLS) {
                    val next = r * COLS + c
                    if (next in occupied && reached.add(next)) queue.add(next)
                }
            }
        }
        return occupied.size - reached.size
    }

    private companion object {
        const val COLS = 11
    }
}
