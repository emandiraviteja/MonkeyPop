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
}
