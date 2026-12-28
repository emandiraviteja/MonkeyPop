package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.bubble.BubbleResolution
import com.ravlal.monkeypop.game.player.PlayerBubble
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShotAttachmentFallbackTest {

    private data class Cell(
        val row: Int,
        val col: Int,
        val x: Float,
        val y: Float,
        val blank: Boolean,
        val hasOccupiedNeighbor: Boolean
    )

    @Test
    fun nearestAttachableFallback_prefersVisibleOccupiedAdjacentOverHiddenOrFloating() {
        val hiddenAdjacent = Cell(row = 0, col = 0, x = 10f, y = -80f, blank = true, hasOccupiedNeighbor = true)
        val visibleFloating = Cell(row = 2, col = 0, x = 10f, y = 10f, blank = true, hasOccupiedNeighbor = false)
        val visibleAdjacent = Cell(row = 2, col = 1, x = 90f, y = 10f, blank = true, hasOccupiedNeighbor = true)
        val occupied = Cell(row = 1, col = 1, x = 90f, y = 0f, blank = false, hasOccupiedNeighbor = true)

        val picked = BubbleResolution.nearestAttachableFallback(
            allCells = listOf(hiddenAdjacent, visibleFloating, visibleAdjacent, occupied),
            x = 12f,
            y = 5f,
            isAvailable = { it.blank },
            isVisible = { it.y > -32f },
            hasOccupiedNeighbor = { it.hasOccupiedNeighbor },
            center = { it.x to it.y }
        )
        assertEquals(visibleAdjacent, picked)
    }

    @Test
    fun nearestAttachableFallback_fallsBackToHiddenOrFloatingWhenNoPreferredCellExists() {
        val hiddenAdjacent = Cell(row = 0, col = 0, x = 10f, y = -80f, blank = true, hasOccupiedNeighbor = true)
        val visibleFloating = Cell(row = 2, col = 0, x = 10f, y = 10f, blank = true, hasOccupiedNeighbor = false)

        val pickedHidden = BubbleResolution.nearestAttachableFallback(
            allCells = listOf(hiddenAdjacent, visibleFloating),
            x = 10f,
            y = 10f,
            isAvailable = { it.blank },
            isVisible = { it.y > -32f },
            hasOccupiedNeighbor = { it.hasOccupiedNeighbor },
            center = { it.x to it.y }
        )
        assertEquals(hiddenAdjacent, pickedHidden)

        val pickedFloating = BubbleResolution.nearestAttachableFallback(
            allCells = listOf(visibleFloating),
            x = 10f,
            y = 10f,
            isAvailable = { it.blank },
            isVisible = { it.y > -32f },
            hasOccupiedNeighbor = { it.hasOccupiedNeighbor },
            center = { it.x to it.y }
        )
        assertEquals(visibleFloating, pickedFloating)
    }

    @Test
    fun nearestAttachableFallback_returnsNullWhenEveryCellIsOccupied() {
        val packed = listOf(
            Cell(0, 0, 0f, 0f, blank = false, hasOccupiedNeighbor = true),
            Cell(0, 1, 75f, 0f, blank = false, hasOccupiedNeighbor = true)
        )
        val picked = BubbleResolution.nearestAttachableFallback(
            allCells = packed,
            x = 0f,
            y = 0f,
            isAvailable = { it.blank },
            isVisible = { true },
            hasOccupiedNeighbor = { it.hasOccupiedNeighbor },
            center = { it.x to it.y }
        )
        assertNull(picked)
    }

    @Test
    fun ceilingAttachTarget_recoversWhenPrimaryCeilingRowsArePacked() {
        // Mirrors Level 179 (row 0 full) and Level 469 (rows mRoot..mRoot+2 full).
        val topFull = (0 until 11).map { Cell(0, it, it * 75f, 0f, blank = false, hasOccupiedNeighbor = true) }
        val lowerOpenNear = Cell(3, 8, 600f, 192f, blank = true, hasOccupiedNeighbor = true)
        val lowerOpenFar = Cell(3, 1, 75f, 192f, blank = true, hasOccupiedNeighbor = true)

        val target = BubbleResolution.ceilingAttachTarget(
            primaryCandidates = topFull,
            allCells = topFull + listOf(lowerOpenNear, lowerOpenFar),
            x = 580f,
            y = 37f,
            isAvailable = { it.blank },
            isVisible = { it.y > -32f },
            hasOccupiedNeighbor = { it.hasOccupiedNeighbor },
            center = { it.x to it.y }
        )
        assertNotNull(target)
        assertEquals(lowerOpenNear, target)
    }

    @Test
    fun shotPath_sampleDistancesInterpolatePortalJumpWithoutLengthInflation() {
        // Portal jump inserts a point at the same cumulative distance (100f).
        val samples = listOf(
            200f to 1000f,
            200f to 900f,
            880f to 900f, // Instant jump across portal
            880f to 850f  // Shorter final segment (50f)
        )
        val cumDist = floatArrayOf(0f, 100f, 100f, 150f)
        val path = PlayerBubble.ShotPath(
            startX = 200f,
            startY = 1000f,
            dx = 0f,
            dy = -1f,
            halfSpan = 500f,
            length = 150f,
            hit = null,
            samples = samples,
            step = 100f,
            wallLeft = 40f,
            sampleDistances = cumDist
        )

        assertEquals(200f, path.positionAt(50f).first, 0.01f)
        assertEquals(950f, path.positionAt(50f).second, 0.01f)
        assertEquals(880f, path.positionAt(100f).first, 0.01f)
        assertEquals(900f, path.positionAt(100f).second, 0.01f)
        assertEquals(880f, path.positionAt(125f).first, 0.01f)
        assertEquals(875f, path.positionAt(125f).second, 0.01f)
        assertEquals(880f, path.positionAt(150f).first, 0.01f)
        assertEquals(850f, path.positionAt(150f).second, 0.01f)
    }

    @Test
    fun shotPath_diagonalPathBouncesInsideWallsAllTheWayToCeiling() {
        val screenWidth = 1080f
        val radius = 37.4f
        val halfSpan = screenWidth / 2f - radius
        val startX = screenWidth / 2f
        val startY = 1637f
        val dx = -0.8f
        val dy = -0.6f
        val ceiling = (startY - radius) / -dy

        val path = PlayerBubble.ShotPath(
            startX = startX,
            startY = startY,
            dx = dx,
            dy = dy,
            halfSpan = halfSpan,
            length = ceiling,
            hit = null,
            wallLeft = radius
        )

        val (endX, endY) = path.positionAt(path.length)
        assertTrue("endX=$endX out of bounds", endX >= radius - 0.01f && endX <= screenWidth - radius + 0.01f)
        assertEquals(radius, endY, 0.5f)
    }

    @Test
    fun matchingClusterAttachTarget_prefersBlueClusterEdgeOverCloserRedNeighbor() {
        // Exact top-left geometry from device screenshot:
        // row 0: (0,0)=B, (0,1)=B, (0,2)=blank
        // row 1: (1,0)=B, (1,1)=B, (1,2)=blank
        // row 2: (2,0)=R
        // row 3: (3,0)=blank (closer in raw Euclidean distance to (75.4, 57.6) than (0,2)!)
        data class ColoredCell(val row: Int, val col: Int, val x: Float, val y: Float, val color: String)
        val grid = mapOf(
            (0 to 0) to ColoredCell(0, 0, 147.4f, 37.4f, "B"),
            (0 to 1) to ColoredCell(0, 1, 222.2f, 37.4f, "B"),
            (0 to 2) to ColoredCell(0, 2, 297.0f, 37.4f, "BLANK"),
            (1 to 0) to ColoredCell(1, 0, 184.8f, 101.7f, "B"),
            (1 to 1) to ColoredCell(1, 1, 259.6f, 101.7f, "B"),
            (1 to 2) to ColoredCell(1, 2, 334.4f, 101.7f, "BLANK"),
            (2 to 0) to ColoredCell(2, 0, 147.4f, 166.0f, "R"),
            (3 to 0) to ColoredCell(3, 0, 184.8f, 230.3f, "BLANK")
        )
        fun neighbors(c: ColoredCell): List<ColoredCell> {
            val offsets = if (c.row % 2 == 0) {
                listOf(-1 to -1, -1 to 0, 0 to -1, 0 to 1, 1 to -1, 1 to 0)
            } else {
                listOf(-1 to 0, -1 to 1, 0 to -1, 0 to 1, 1 to 0, 1 to 1)
            }
            return offsets.mapNotNull { (dr, dc) -> grid[(c.row + dr) to (c.col + dc)] }
        }

        val target = BubbleResolution.matchingClusterAttachTarget(
            hit = grid.getValue(0 to 0),
            shotColor = "B",
            neighbors = ::neighbors,
            colorOf = { it.color },
            x = 75.4f,
            y = 57.6f,
            isAvailable = { it.color == "BLANK" },
            isVisible = { it.y > -32f },
            center = { it.x to it.y }
        )

        assertEquals(grid.getValue(0 to 2), target)
    }

    @Test
    fun ceilingAttachTarget_rejectsOppositeEdgeSlotWhenTopLeftCornerIsPacked() {
        // Mirrors Level 119 row 0 = "yrrbrrbrry0" (only col 10 open at far right)
        // when a shot sails past (0,0) orange into the top-left ceiling corner.
        val gw = 74.775f
        val gh = 64.306f
        val left = 110.04f
        val r = gw / 2f
        val row0 = (0 until 11).map { c ->
            Cell(0, c, left + c * gw + r, r, blank = (c == 10), hasOccupiedNeighbor = true)
        }
        val row1 = (0 until 11).map { c ->
            Cell(1, c, left + (c + 0.5f) * gw + r, gh + r, blank = (c == 10), hasOccupiedNeighbor = true)
        }
        val localLeftOpen = Cell(2, 0, left + r, 2f * gh + r, blank = true, hasOccupiedNeighbor = true)

        val target = BubbleResolution.ceilingAttachTarget(
            primaryCandidates = row0,
            allCells = row0 + row1 + localLeftOpen,
            x = 59.3f,
            y = r,
            isAvailable = { it.blank },
            isVisible = { it.y > -gh * 0.5f },
            hasOccupiedNeighbor = { it.hasOccupiedNeighbor },
            center = { it.x to it.y },
            maxPrimaryDistance = 2.25f * gw
        )
        assertEquals(localLeftOpen, target)
    }

    @Test
    fun ceilingAttachTarget_keepsNearbyTopRightCornerSlot() {
        val gw = 74.775f
        val gh = 64.306f
        val left = 110.04f
        val r = gw / 2f
        val row0 = (0 until 11).map { c ->
            Cell(0, c, left + c * gw + r, r, blank = (c == 10), hasOccupiedNeighbor = true)
        }
        val localLeftOpen = Cell(2, 0, left + r, 2f * gh + r, blank = true, hasOccupiedNeighbor = true)

        val target = BubbleResolution.ceilingAttachTarget(
            primaryCandidates = row0,
            allCells = row0 + localLeftOpen,
            x = 1029.6f,
            y = r,
            isAvailable = { it.blank },
            isVisible = { it.y > -gh * 0.5f },
            hasOccupiedNeighbor = { it.hasOccupiedNeighbor },
            center = { it.x to it.y },
            maxPrimaryDistance = 2.25f * gw
        )
        assertEquals(row0[10], target)
    }

    @Test
    fun canPopSealedMatch_trueForSealedLevel126TopLeftOrangeCluster() {
        // Exact LV 126 top-left corner: (0,0)-(0,1)-(0,2) = Y, walled off by (0,3)=P, (1,0)=G, (1,1)=G, (1,2)=P.
        data class ColoredCell(val row: Int, val col: Int, val color: String)
        val grid = mapOf(
            (0 to 0) to ColoredCell(0, 0, "Y"),
            (0 to 1) to ColoredCell(0, 1, "Y"),
            (0 to 2) to ColoredCell(0, 2, "Y"),
            (0 to 3) to ColoredCell(0, 3, "P"),
            (1 to 0) to ColoredCell(1, 0, "G"),
            (1 to 1) to ColoredCell(1, 1, "G"),
            (1 to 2) to ColoredCell(1, 2, "P"),
            (2 to 0) to ColoredCell(2, 0, "BLANK"),
            (2 to 1) to ColoredCell(2, 1, "R")
        )
        fun neighbors(c: ColoredCell): List<ColoredCell> {
            val offsets = if (c.row % 2 == 0) {
                listOf(-1 to -1, -1 to 0, 0 to -1, 0 to 1, 1 to -1, 1 to 0)
            } else {
                listOf(-1 to 0, -1 to 1, 0 to -1, 0 to 1, 1 to 0, 1 to 1)
            }
            return offsets.mapNotNull { (dr, dc) -> grid[(c.row + dr) to (c.col + dc)] }
        }
        val hit = grid.getValue(0 to 0)
        assertNull(
            BubbleResolution.matchingClusterAttachTarget(
                hit = hit,
                shotColor = "Y",
                neighbors = ::neighbors,
                colorOf = { it.color },
                x = 73.1f,
                y = 45.5f,
                isAvailable = { it.color == "BLANK" },
                isVisible = { true },
                center = { it.col * 75f to it.row * 64f }
            )
        )
        assertTrue(
            BubbleResolution.canPopSealedMatch(
                hit = hit,
                shotColor = "Y",
                neighbors = ::neighbors,
                colorOf = { it.color },
                isMatchColor = { it != "BLANK" }
            )
        )
    }

    @Test
    fun ceilingCornerSealedMatch_matchesRightAndLeftTopCornersWithinMargin() {
        val gw = 74.775f
        val gh = 64.306f
        val left = 110.04f
        val r = gw / 2f
        data class ColoredCell(val row: Int, val col: Int, val color: String)
        val grid = mapOf(
            // Left corner: (0,0)-(0,1)-(0,2) = Y
            (0 to 0) to ColoredCell(0, 0, "Y"),
            (0 to 1) to ColoredCell(0, 1, "Y"),
            (0 to 2) to ColoredCell(0, 2, "Y"),
            // Right corner: (0,9)-(0,10) = Y, (1,9) = G, (1,10) = G (blocked)
            (0 to 9) to ColoredCell(0, 9, "Y"),
            (0 to 10) to ColoredCell(0, 10, "Y"),
            (1 to 9) to ColoredCell(1, 9, "G"),
            (1 to 10) to ColoredCell(1, 10, "G"),
            (2 to 10) to ColoredCell(2, 10, "BLANK")
        )
        fun neighbors(c: ColoredCell): List<ColoredCell> {
            val offsets = if (c.row % 2 == 0) {
                listOf(-1 to -1, -1 to 0, 0 to -1, 0 to 1, 1 to -1, 1 to 0)
            } else {
                listOf(-1 to 0, -1 to 1, 0 to -1, 0 to 1, 1 to 0, 1 to 1)
            }
            return offsets.mapNotNull { (dr, dc) -> grid[(c.row + dr) to (c.col + dc)] }
        }
        fun center(c: ColoredCell): Pair<Float, Float> =
            (left + (c.col + (c.row % 2) * 0.5f) * gw + r) to (c.row * gh + r)

        val corners = listOf(grid.getValue(0 to 0), grid.getValue(0 to 10))
        // Right margin ceiling miss at (1029.6, 37.4) matches (0, 10)
        assertEquals(
            grid.getValue(0 to 10),
            BubbleResolution.ceilingCornerSealedMatch(
                cornerCandidates = corners,
                shotColor = "Y",
                x = 1029.6f,
                y = r,
                maxDistance = 2.25f * gw,
                neighbors = ::neighbors,
                colorOf = { it.color },
                isMatchColor = { it != "BLANK" },
                center = ::center
            )
        )
        // Left margin ceiling miss at (59.3, 37.4) matches (0, 0)
        assertEquals(
            grid.getValue(0 to 0),
            BubbleResolution.ceilingCornerSealedMatch(
                cornerCandidates = corners,
                shotColor = "Y",
                x = 59.3f,
                y = r,
                maxDistance = 2.25f * gw,
                neighbors = ::neighbors,
                colorOf = { it.color },
                isMatchColor = { it != "BLANK" },
                center = ::center
            )
        )
        // Wrong color shot does not pop the corner cluster
        assertNull(
            BubbleResolution.ceilingCornerSealedMatch(
                cornerCandidates = corners,
                shotColor = "R",
                x = 1029.6f,
                y = r,
                maxDistance = 2.25f * gw,
                neighbors = ::neighbors,
                colorOf = { it.color },
                isMatchColor = { it != "BLANK" },
                center = ::center
            )
        )
    }
}
