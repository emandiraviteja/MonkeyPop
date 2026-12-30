package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.game.bubble.BubbleResolution
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BubbleResolutionTest {
    @Test fun popStaggerIsBriefAndBoundedForVeryLargeMatches() {
        assertEquals(0L, BubbleResolution.popDelayMillis(-2))
        assertEquals(35L, BubbleResolution.popDelayMillis(1))
        assertEquals(245L, BubbleResolution.popDelayMillis(100))
    }

    @Test fun pulseWaveSkipsClearedBoardAndRejectsInvalidOrdinal() {
        assertNull(BubbleResolution.pulseRowIndex(0, 0))
        assertNull(BubbleResolution.pulseRowIndex(3, -1))
    }

    @Test fun pulseWaveCyclesOnlyAcrossRowsThatStillContainBubbles() {
        assertEquals(0, BubbleResolution.pulseRowIndex(3, 0))
        assertEquals(1, BubbleResolution.pulseRowIndex(3, 1))
        assertEquals(2, BubbleResolution.pulseRowIndex(3, 2))
        assertEquals(0, BubbleResolution.pulseRowIndex(3, 3))
        assertEquals(1, BubbleResolution.pulseRowIndex(2, 3))
    }

    @Test fun ceilingSupportDoesNotCrossBlankCellsAndKeepsSeparateTopRoots() {
        val cells = listOf(Cell(0, true), Cell(1, true), Cell(2, false), Cell(3, true), Cell(4, true))
        val edges = mapOf(
            cells[0] to listOf(cells[1]),
            cells[1] to listOf(cells[0], cells[2]),
            cells[2] to listOf(cells[1], cells[3]),
            cells[3] to listOf(cells[2], cells[4]),
            cells[4] to listOf(cells[3])
        )

        val reached = BubbleResolution.connectedFrom(
            roots = listOf(cells[0], cells[3]),
            neighbors = { edges[it].orEmpty() },
            isOccupied = { it.occupied }
        )

        assertEquals(setOf(cells[0], cells[1], cells[3], cells[4]), reached)
        assertFalse(cells[2] in reached)
        assertTrue(cells[4] in reached)
    }

    @Test fun colorChainClearsAdjacentMatchingGroupsInCascadeOrder() {
        val a = listOf(Cell(0, true), Cell(1, true), Cell(2, true))
        val b = listOf(Cell(3, true), Cell(4, true), Cell(5, true))
        val c = listOf(Cell(6, true), Cell(7, true), Cell(8, true))
        val graph = mapOf(
            a[0] to listOf(a[1]), a[1] to listOf(a[0], a[2]),
            a[2] to listOf(a[1], b[0]), b[0] to listOf(a[2], b[1]),
            b[1] to listOf(b[0], b[2]), b[2] to listOf(b[1], c[0]),
            c[0] to listOf(b[2], c[1]), c[1] to listOf(c[0], c[2]), c[2] to listOf(c[1])
        )
        val colors = (a.map { it to "red" } + b.map { it to "blue" } + c.map { it to "green" }).toMap()

        val groups = BubbleResolution.colorChainGroups(
            root = a[0], neighbors = { graph[it].orEmpty() }, colorOf = { colors.getValue(it) },
            isMatchColor = { true }
        )

        assertEquals(listOf(3, 3, 3), groups.map { it.size })
        assertTrue(groups.all { it.first().second == 0 })
    }

    @Test fun colorChainDoesNotBridgeThroughAnAdjacentNonMatchingGroup() {
        val root = listOf(Cell(0, true), Cell(1, true), Cell(2, true))
        val small = listOf(Cell(3, true), Cell(4, true))
        val beyond = listOf(Cell(5, true), Cell(6, true), Cell(7, true))
        val graph = mapOf(
            root[0] to listOf(root[1]), root[1] to listOf(root[0], root[2]),
            root[2] to listOf(root[1], small[0]), small[0] to listOf(root[2], small[1], beyond[0]),
            small[1] to listOf(small[0]), beyond[0] to listOf(small[0], beyond[1]),
            beyond[1] to listOf(beyond[0], beyond[2]), beyond[2] to listOf(beyond[1])
        )
        val colors = (root.map { it to "red" } + small.map { it to "blue" } + beyond.map { it to "green" }).toMap()

        val groups = BubbleResolution.colorChainGroups(
            root = root[0], neighbors = { graph[it].orEmpty() }, colorOf = { colors.getValue(it) },
            isMatchColor = { true }
        )

        assertEquals(listOf(3), groups.map { it.size })
    }

    @Test fun colorBoosterResolutionStopsAtColorBoundaries() {
        val red = listOf(Cell(0, true), Cell(1, true), Cell(2, true))
        val blue = Cell(3, true)
        val graph = mapOf(
            red[0] to listOf(red[1]), red[1] to listOf(red[0], red[2]),
            red[2] to listOf(red[1], blue), blue to listOf(red[2])
        )
        val colors = (red.map { it to "red" } + (blue to "blue")).toMap()
        val removed = BubbleResolution.connectedDepths(
            root = red[0], neighbors = { graph[it].orEmpty() },
            canTraverse = { colors[it] == "red" }
        )
        assertEquals(listOf(0, 1, 2), removed.map { it.second })
        assertTrue(removed.none { it.first == blue })
    }

    @Test fun bombResolutionStopsAfterTwoAdjacencyStepsEvenWithCycles() {
        val cells = (0..4).map { Cell(it, true) }
        val graph = mapOf(
            cells[0] to listOf(cells[1], cells[2]),
            cells[1] to listOf(cells[0], cells[2], cells[3]),
            cells[2] to listOf(cells[0], cells[1], cells[3]),
            cells[3] to listOf(cells[1], cells[2], cells[4]),
            cells[4] to listOf(cells[3])
        )
        val blast = BubbleResolution.connectedDepths(
            root = cells[0], neighbors = { graph[it].orEmpty() },
            canTraverse = { true }, maxDepth = 2
        )
        assertEquals(mapOf(cells[0] to 0, cells[1] to 1, cells[2] to 1, cells[3] to 2), blast.toMap())
        assertTrue(cells[4] !in blast.map { it.first })
    }

    @Test fun attachmentChoosesClosestOpenCellAndRejectsOccupiedOrOffscreenCells() {
        val cells = listOf(
            Slot("occupied", 0f, 0f, available = false),
            Slot("offscreen", 10f, 0f, available = false),
            Slot("near", 20f, 0f, available = true),
            Slot("far", 90f, 0f, available = true)
        )

        val result = BubbleResolution.nearestAvailable(
            candidates = cells,
            x = 18f,
            y = 0f,
            isAvailable = { it.available },
            center = { it.x to it.y }
        )

        assertEquals(cells[2], result)
        assertNull(BubbleResolution.nearestAvailable(cells, 0f, 0f, { false }) { it.x to it.y })
    }

    @Test fun nextGateOpenIndexSkipsDestroyedAndPlayerOccupiedCells() {
        val intact = listOf(true, false, false, true, true)
        assertEquals(0, BubbleResolution.nextGateOpenIndex(intact.size, -1) { intact[it] })
        assertEquals(3, BubbleResolution.nextGateOpenIndex(intact.size, 0) { intact[it] })
        assertEquals(4, BubbleResolution.nextGateOpenIndex(intact.size, 3) { intact[it] })
        assertEquals(0, BubbleResolution.nextGateOpenIndex(intact.size, 4) { intact[it] })
        assertNull(BubbleResolution.nextGateOpenIndex(intact.size, 0) { false })
        assertNull(BubbleResolution.nextGateOpenIndex(0, -1) { true })
    }

    @Test fun bombingSupportBridgeOrOpeningGateDropsDisconnectedBubbles() {
        // ceiling -> gate -> leftOrange1 -> leftOrange2
        // ceiling -> rightSide
        val ceiling = Cell(0, occupied = true)
        val gate = Cell(1, occupied = true)
        val leftOrange1 = Cell(2, occupied = true)
        val leftOrange2 = Cell(3, occupied = true)
        val rightSide = Cell(4, occupied = true)
        val graph = mapOf(
            ceiling to listOf(gate, rightSide),
            gate to listOf(ceiling, leftOrange1),
            leftOrange1 to listOf(gate, leftOrange2),
            leftOrange2 to listOf(leftOrange1),
            rightSide to listOf(ceiling)
        )

        val beforeOpen = BubbleResolution.connectedFrom(
            roots = listOf(ceiling),
            neighbors = { graph[it].orEmpty() },
            isOccupied = { it.occupied }
        )
        assertTrue(leftOrange1 in beforeOpen && leftOrange2 in beforeOpen)

        val openGate = gate.copy(occupied = false)
        val afterGraph = mapOf(
            ceiling to listOf(openGate, rightSide),
            openGate to listOf(ceiling, leftOrange1),
            leftOrange1 to listOf(openGate, leftOrange2),
            leftOrange2 to listOf(leftOrange1),
            rightSide to listOf(ceiling)
        )
        val afterOpen = BubbleResolution.connectedFrom(
            roots = listOf(ceiling),
            neighbors = { afterGraph[it].orEmpty() },
            isOccupied = { it.occupied }
        )
        assertTrue(ceiling in afterOpen && rightSide in afterOpen)
        assertFalse(leftOrange1 in afterOpen)
        assertFalse(leftOrange2 in afterOpen)
    }

    @Test fun matchingClusterAttachTarget_ignoresSapMaskedCells() {
        val hit = SapCell(id = 0, color = BubbleColor.RED, hasSap = true, x = 0f, y = 0f)
        val sapBridge = SapCell(id = 1, color = BubbleColor.RED, hasSap = true, x = 1f, y = 0f)
        val openNextToSap = SapCell(id = 2, color = BubbleColor.BLANK, hasSap = false, x = 2f, y = 0f)
        val graph = mapOf(
            hit to listOf(sapBridge),
            sapBridge to listOf(hit, openNextToSap),
            openNextToSap to listOf(sapBridge)
        )

        val result = BubbleResolution.matchingClusterAttachTarget(
            hit = hit,
            shotColor = BubbleColor.RED,
            neighbors = { graph[it].orEmpty() },
            colorOf = { if (it.hasSap) BubbleColor.BLANK else it.color },
            x = 0f,
            y = 0f,
            isAvailable = { it.color == BubbleColor.BLANK },
            isVisible = { true },
            center = { it.x to it.y }
        )
        assertNull(result)
    }

    private data class Cell(val id: Int, val occupied: Boolean)
    private data class SapCell(
        val id: Int,
        val color: BubbleColor,
        val hasSap: Boolean,
        val x: Float,
        val y: Float
    )
    private data class Slot(val id: String, val x: Float, val y: Float, val available: Boolean)
}
