package com.ravlal.monkeypop

import java.util.ArrayDeque
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CollectLevelConnectivityTest {
    @Test fun levels101To150KeepTheirTargetsAndHaveDistinctAnchoredBoards() {
        val byNumber = LevelCatalogTestLoader.loadAll().associateBy { it.number }
        val silhouettes = HashSet<String>()
        for (number in 101..150) {
            val raw = byNumber.getValue(number)
            val rows = raw.rows
            val board = raw.board
            val occupied = board.indices.filterTo(HashSet()) { board[it] != '0' }
            val reached = HashSet<Int>()
            val pending = ArrayDeque<Int>()
            for (index in 0..10) if (index in occupied) {
                reached.add(index)
                pending.add(index)
            }
            while (pending.isNotEmpty()) {
                val index = pending.removeFirst()
                val row = index / 11
                val column = index % 11
                val diagonal = column + if (row % 2 == 0) -1 else 1
                for ((r, c) in listOf(
                    row to column - 1, row to column + 1,
                    row - 1 to column, row - 1 to diagonal,
                    row + 1 to column, row + 1 to diagonal
                )) {
                    val next = r * 11 + c
                    if (r in rows.indices && c in 0..10 && next in occupied && reached.add(next)) {
                        pending.add(next)
                    }
                }
            }
            assertEquals("Floating cells in level $number", occupied.size, reached.size)
            assertTrue("Duplicate layout in level $number",
                silhouettes.add(board.map { if (it == '0') '0' else '1' }.joinToString("")))
            assertEquals(5 + (number - 101) / 5, raw.target)
            assertEquals(raw.target, board.count { it == 'x' })
            val expectedMoves = when {
                number == 126 -> 18
                number == 148 -> 21
                number in 125..130 -> 18
                number in 131..135 -> 19
                number in 136..140 -> 20
                number in 141..149 -> 21
                number == 150 -> 22
                else -> 16 - (number - 101) / 12
            }
            if (number in 125..150) {
                assertEquals("Level $number should be spreading_sap", "spreading_sap", raw.levelType)
            }
            assertEquals("Unexpected move count in level $number", expectedMoves, raw.player.length)
            assertTrue(rows.all { it.length == 11 })
            assertTrue(raw.player.all { it in board })
            assertTrue(board.indices.filter { board[it] == 'x' }.all { it % 11 in 3..7 })
        }
    }
}
