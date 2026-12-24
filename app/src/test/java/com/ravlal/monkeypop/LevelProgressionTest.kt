package com.ravlal.monkeypop

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelProgressionTest {
    @Test
    fun firstHundredBoardsHaveUniqueIncreasingTargetsAndConnectedLayouts() {
        val asset = listOf(
            File("src/main/assets/data.xml"),
            File("app/src/main/assets/data.xml")
        ).first { it.isFile }
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(asset)
        val layouts = mutableSetOf<List<String>>()
        var previousTarget = 0
        var previousShape: String? = null

        for (level in 1..100) {
            val element = document.getElementsByTagName("level$level").item(0) as org.w3c.dom.Element
            fun field(name: String) = element.getElementsByTagName(name).item(0).textContent.trim()
            val rows = field("bubble").split(Regex("\\s+"))
            val target = field("target").toInt()
            val queue = field("player")
            assertEquals("Level $level must be a pop level", "pop", field("level_type"))
            assertTrue("Level $level target must increase", target > previousTarget)
            previousTarget = target
            assertTrue("Level $level has an invalid row", rows.withIndex().all {
                it.value.length == 11 && (it.index % 2 == 0 || it.value.last() == '0')
            })
            val colors = rows.joinToString("").filter { it != '0' }.toSet()
            assertTrue("Level $level has an invalid bubble", colors.all { it in "rybgpk" })
            assertTrue("Level $level has an invalid shooter queue", queue.isNotEmpty() && queue.all { it in colors })
            assertEquals("Level $level target must match its board", target, rows.sumOf { row -> row.count { it != '0' } })
            assertTrue("Level $level has a duplicate shape", layouts.add(rows.map { row ->
                row.map { if (it == '0') '0' else '1' }.joinToString("")
            }))
            val shape = rows.joinToString("") { row ->
                row.map { if (it == '0') '0' else '1' }.joinToString("")
            }
            previousShape?.let { previous ->
                val length = maxOf(previous.length, shape.length)
                val differences = previous.padEnd(length, '0').zip(shape.padEnd(length, '0'))
                    .count { (a, b) -> a != b }
                assertTrue("Levels ${level - 1} and $level have too similar a silhouette", differences >= 12)
            }
            previousShape = shape

            val cells = rows.flatMapIndexed { row, line ->
                line.mapIndexedNotNull { column, color ->
                    if (color == '0') null else (2 * column + row % 2) to row
                }
            }.toSet()
            val connected = cells.filter { it.second == 0 }.toMutableSet()
            val pending = ArrayDeque(connected)
            while (pending.isNotEmpty()) {
                val (x, y) = pending.removeFirst()
                for ((dx, dy) in listOf(-2 to 0, 2 to 0, -1 to -1, 1 to -1, -1 to 1, 1 to 1)) {
                    val neighbor = (x + dx) to (y + dy)
                    if (neighbor in cells && connected.add(neighbor)) pending.addLast(neighbor)
                }
            }
            assertEquals("Level $level contains floating bubbles", cells.size, connected.size)
        }
    }
}
