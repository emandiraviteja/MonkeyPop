package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.bubble.ShotGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShotGeometryTest {
    @Test fun sweptShotUsesFirstContactAcrossFrameLengths() {
        fun entry(x: Double, y: Double, length: Double) =
            ShotGeometry.entryDistance(0.0, 10.0, 0.0, -1.0, length, x, y, 1.0)
        assertEquals(4.0, entry(0.0, 5.0, 10.0)!!, 1e-9)
        assertEquals(5.0, entry(1.0, 5.0, 10.0)!!, 1e-9)
        assertEquals(0.0, entry(0.0, 10.0, 10.0)!!, 1e-9)
        assertNull(entry(0.0, 5.0, 3.0))
        assertNull(entry(2.0, 5.0, 10.0))
        assertNull(entry(0.0, 12.0, 10.0))
    }
}
