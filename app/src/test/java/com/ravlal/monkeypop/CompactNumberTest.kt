package com.ravlal.monkeypop

import com.ravlal.monkeypop.ui.compactCount
import org.junit.Assert.assertEquals
import org.junit.Test

class CompactNumberTest {

    @Test
    fun formatsCompactCountsWithoutDroppingSuffix() {
        assertEquals("0", compactCount(-5))
        assertEquals("0", compactCount(0))
        assertEquals("999", compactCount(999))
        assertEquals("1K", compactCount(1_000))
        assertEquals("1.5K", compactCount(1_500))
        assertEquals("2K", compactCount(2_000))
        assertEquals("10K", compactCount(9_999))
        assertEquals("10K", compactCount(10_000))
        assertEquals("95K", compactCount(95_000))
        assertEquals("1M", compactCount(1_000_000))
        assertEquals("2.5M", compactCount(2_500_000))
        assertEquals("10M", compactCount(10_000_000))
    }
}
