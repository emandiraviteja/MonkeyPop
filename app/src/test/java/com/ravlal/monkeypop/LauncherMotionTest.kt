package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.player.LauncherMotion
import com.ravlal.monkeypop.game.player.PlayerBubble
import org.junit.Assert.*
import org.junit.Test

class LauncherMotionTest {
    @Test fun followsBoundedSequenceWithSmoothTransitions() {
        val motion = LauncherMotion(1000f)
        assertEquals(500f, motion.x, 0.01f)
        for (target in listOf(340f, 160f, 500f, 660f, 840f, 500f, 340f)) {
            val start = motion.x
            motion.nextTurn()
            assertTrue(motion.isMoving)
            motion.nextTurn() // Ignore duplicate turn requests.
            assertFalse(motion.advance(0))
            assertEquals(start, motion.x, 0.01f)
            assertFalse(motion.advance(175))
            assertEquals((start + target) / 2f, motion.x, 0.02f)
            assertTrue(motion.advance(175))
            assertEquals(target, motion.x, 0.02f)
            assertFalse(motion.isMoving)
            assertFalse(motion.advance(100))
        }
    }

    @Test fun reboundsAtPhysicalWallsFromOffCenter() {
        val path = PlayerBubble.ShotPath(20f, 100f, -1f, -1f, 45f, 200f, null, wallLeft = 5f)
        assertEquals(20f, path.xAt(0f), 0.01f)
        assertEquals(5f, path.xAt(15f), 0.01f)
        assertEquals(15f, path.xAt(25f), 0.01f)
        assertEquals(95f, path.xAt(105f), 0.01f)
        assertEquals(85f, path.xAt(115f), 0.01f)
    }

    @Test fun repeatedReboundsStayInsideWallsAcrossViewportWidths() {
        for ((width, radius) in listOf(320f to 20f, 720f to 28f, 1080f to 32f)) {
            val left = radius
            val halfSpan = width / 2f - radius
            val center = width / 2f
            val rightward = PlayerBubble.ShotPath(center, 900f, 1f, -0.25f, halfSpan, 2_000f, null, wallLeft = left)
            val leftward = PlayerBubble.ShotPath(center, 900f, -1f, -0.25f, halfSpan, 2_000f, null, wallLeft = left)

            for (distance in 0..2_000 step 7) {
                for (path in listOf(rightward, leftward)) {
                    assertTrue("x=${path.xAt(distance.toFloat())} width=$width", path.xAt(distance.toFloat()) >= left - 0.001f)
                    assertTrue("x=${path.xAt(distance.toFloat())} width=$width", path.xAt(distance.toFloat()) <= width - radius + 0.001f)
                    assertEquals(900f - distance * 0.25f, path.yAt(distance.toFloat()), 0.01f)
                    assertEquals(path.xAt(distance.toFloat()), path.positionAt(distance.toFloat()).first, 0.001f)
                    assertEquals(path.yAt(distance.toFloat()), path.positionAt(distance.toFloat()).second, 0.001f)
                }
            }
        }
    }

    @Test fun sampledMechanicPathUsesTheSamePreviewAndFlightCoordinates() {
        val samples = listOf(100f to 500f, 130f to 450f, 155f to 400f, 180f to 350f)
        val path = PlayerBubble.ShotPath(100f, 500f, 1f, -1f, 80f, 3f, null, samples, 1f, 20f)

        for (step in 0..30) {
            val distance = step / 10f
            val point = path.positionAt(distance)
            assertEquals(path.xAt(distance), point.first, 0.001f)
            assertEquals(path.yAt(distance), point.second, 0.001f)
        }
        assertEquals(samples.last().first, path.positionAt(path.length).first, 0.001f)
        assertEquals(samples.last().second, path.positionAt(path.length).second, 0.001f)
    }
}
