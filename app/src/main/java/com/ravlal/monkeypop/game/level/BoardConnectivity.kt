package com.ravlal.monkeypop.game.level

import java.util.ArrayDeque
import java.util.PriorityQueue

/** Ceiling attachment on the same eleven-column staggered grid as BubbleSystem. */
internal object BoardConnectivity {
    private const val WIDTH = 11

    data class Repair(val board: String, val added: Int)
    private data class Step(val cell: Int, val distance: Int)

    fun isConnected(board: String): Boolean {
        require(board.length % WIDTH == 0)
        val cells = board.toCharArray()
        val connected = ceilingComponent(cells)
        return cells.indices.all { cells[it] == '0' || connected[it] }
    }

    /** Adds only ordinary support bubbles; never moves an item or changes a template. */
    fun repair(board: String): Repair {
        require(board.length % WIDTH == 0 && board.isNotEmpty())
        val cells = board.toCharArray()
        val support = cells.firstOrNull { it in "rybgpk" }
            ?: throw IllegalArgumentException("A generated board needs a playable color")
        var added = 0
        while (true) {
            val connected = ceilingComponent(cells)
            if (cells.indices.all { cells[it] == '0' || connected[it] }) break
            val distance = IntArray(cells.size) { Int.MAX_VALUE }
            val previous = IntArray(cells.size) { -1 }
            val pending = PriorityQueue<Step>(compareBy<Step> { it.distance }.thenBy { it.cell })
            for (cell in cells.indices) if (connected[cell]) {
                distance[cell] = 0
                pending.add(Step(cell, 0))
            }
            var destination = -1
            while (pending.isNotEmpty()) {
                val step = pending.remove()
                val cell = step.cell
                if (step.distance != distance[cell]) continue
                if (cells[cell] != '0' && !connected[cell]) {
                    destination = cell
                    break
                }
                for (neighbor in neighbors(cell, cells.size)) {
                    val cost = if (cells[neighbor] == '0') 1 else 0
                    val next = distance[cell] + cost
                    if (next >= distance[neighbor]) continue
                    distance[neighbor] = next
                    previous[neighbor] = cell
                    pending.add(Step(neighbor, next))
                }
            }
            check(destination >= 0) { "Could not connect generated board" }
            var cell = destination
            while (cell >= 0 && !connected[cell]) {
                if (cells[cell] == '0') {
                    cells[cell] = support
                    added++
                }
                cell = previous[cell]
            }
            check(added <= cells.size) { "Connectivity repair did not converge" }
        }
        return Repair(cells.concatToString(), added)
    }

    private fun ceilingComponent(cells: CharArray): BooleanArray {
        val seen = BooleanArray(cells.size)
        val pending = ArrayDeque<Int>()
        for (cell in 0 until minOf(WIDTH, cells.size)) if (cells[cell] != '0') {
            seen[cell] = true
            pending.add(cell)
        }
        while (pending.isNotEmpty()) {
            for (neighbor in neighbors(pending.removeFirst(), cells.size)) {
                if (cells[neighbor] != '0' && !seen[neighbor]) {
                    seen[neighbor] = true
                    pending.add(neighbor)
                }
            }
        }
        return seen
    }

    private fun neighbors(cell: Int, size: Int): IntArray {
        val row = cell / WIDTH
        val column = cell % WIDTH
        val candidates = intArrayOf(
            cell - 1, cell + 1,
            cell - WIDTH + if (row % 2 == 0) -1 else 0,
            cell - WIDTH + if (row % 2 == 0) 0 else 1,
            cell + WIDTH + if (row % 2 == 0) -1 else 0,
            cell + WIDTH + if (row % 2 == 0) 0 else 1
        )
        return candidates.filterIndexed { edge, index ->
            index in 0 until size && when (edge) {
                0 -> column > 0
                1 -> column < WIDTH - 1
                2, 4 -> column > 0 || row % 2 == 1
                else -> column < WIDTH - 1 || row % 2 == 0
            }
        }.toIntArray()
    }
}
