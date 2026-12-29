package com.ravlal.monkeypop

import java.io.DataInputStream
import java.io.File
import java.io.RandomAccessFile
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class KeyCollectionTest {
    private fun locate(path: String) = listOf(File(path), File("app/$path")).first { it.isFile }

    @Test fun packagedIndexRestoresOriginalsAndMatchesJsonCatalog() {
        RandomAccessFile(locate("build/generated/levelAssets/levels.mpidx"), "r").use { file ->
            assertEquals(0x4D504C56, file.readInt())
            assertEquals(1, file.readInt())
            val count = file.readInt()
            assertEquals(com.ravlal.monkeypop.generated.GeneratedLevelCatalog.COUNT, count)
            val sampleLevels = if (count >= 2020) (1..5) + (2001..2020) else (1..5).toList()
            for (level in sampleLevels) {
                file.seek(12L + (level - 1) * 12L)
                val offset = file.readLong()
                val size = file.readInt()
                val bytes = ByteArray(size)
                file.seek(12L + count * 12L + offset)
                file.readFully(bytes)
                DataInputStream(bytes.inputStream()).use {
                    assertEquals(if (level <= 5) "pop" else "key_collection", it.readUTF())
                }
            }
        }
    }

    @Test fun authoredBoardsHaveUniqueConnectedLayoutsAndReachableKeys() {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(locate("src/main/assets/data.xml")).documentElement
        val shapes = mutableSetOf<String>()
        val offsets = listOf(-2 to 0, 2 to 0, -1 to -1, 1 to -1, -1 to 1, 1 to 1)
        val colors = "rybgpk"
        for (level in 2001..2020) {
            val element = root.getElementsByTagName("level$level").item(0) as Element
            fun field(name: String) = element.getElementsByTagName(name).item(0).textContent.trim()
            val rows = field("bubble").split(Regex("\\s+"))
            assertTrue("Level $level width", rows.all { it.length == 11 })
            val board = rows.joinToString("")
            assertTrue(board.all { it in "0rybgpkzZ" })
            assertEquals("key_collection", field("level_type"))
            assertEquals(board.count { it != '0' }, field("target").toInt())
            assertTrue(field("player").isNotBlank() && field("player").all { it in colors && it in board })
            assertTrue(board.count { it == 'z' } in 2..5 && 'Z' in board)
            assertTrue("Level $level duplicate layout", shapes.add(board.map { if (it == '0') '0' else '1' }.joinToString("")))

            val cells = mutableMapOf<Pair<Int, Int>, Char>()
            rows.forEachIndexed { row, line -> line.forEachIndexed { col, value ->
                if (value != '0') cells[(2 * col + row % 2) to row] = value
            } }
            fun neighbors(p: Pair<Int, Int>) = offsets.map { (x, y) -> (p.first + x) to (p.second + y) }
                .filter { it in cells }
            fun connected(seeds: Collection<Pair<Int, Int>>, allowed: (Pair<Int, Int>) -> Boolean): Set<Pair<Int, Int>> {
                val seen = seeds.toMutableSet()
                val queue = ArrayDeque(seen)
                while (queue.isNotEmpty()) {
                    for (next in neighbors(queue.removeFirst())) {
                        if (allowed(next) && seen.add(next)) queue.addLast(next)
                    }
                }
                return seen
            }
            val top = cells.keys.filter { it.second == 0 }
            assertTrue(top.isNotEmpty())
            assertEquals("Level $level connected", cells.size, connected(top) { true }.size)
            for ((position, value) in cells) if (value == 'z') {
                assertTrue("Level $level key has matching group", neighbors(position).any { neighbor ->
                    val color = cells.getValue(neighbor)
                    color in colors && connected(listOf(neighbor)) { cells[it] == color }.size >= 3
                })
            }
        }
    }
}
