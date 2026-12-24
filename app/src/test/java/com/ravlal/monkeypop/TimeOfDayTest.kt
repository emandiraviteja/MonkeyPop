package com.ravlal.monkeypop

import com.ravlal.monkeypop.ui.components.isNightHour
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeOfDayTest {
    @Test fun switchesAtSixAmAndSixPm() {
        assertTrue(isNightHour(5))
        assertFalse(isNightHour(6))
        assertFalse(isNightHour(17))
        assertTrue(isNightHour(18))
        assertTrue(isNightHour(0))
    }
}
