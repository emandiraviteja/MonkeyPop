package com.ravlal.monkeypop

import androidx.compose.ui.unit.dp
import com.ravlal.monkeypop.ui.dialogs.compactDialogWidth
import com.ravlal.monkeypop.ui.theme.calculateMonkeyPopDimens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResponsiveMetricsTest {
    @Test fun compactPhonesHaveSmallerControlsWithUsableTouchTargets() {
        val small = calculateMonkeyPopDimens(320.dp, 568.dp)
        val phone = calculateMonkeyPopDimens(360.dp, 780.dp)
        assertTrue(small.button.wheel < phone.button.wheel)
        assertTrue(small.button.wheel >= 48.dp)
        assertTrue(small.button.booster >= 48.dp)
        assertTrue(small.dialog.width < phone.dialog.width)
    }

    @Test fun dialogWidthsFitCompactAndShortWindows() {
        assertTrue(compactDialogWidth(320.dp, 320.dp, 568.dp) <= 263.dp)
        assertTrue(compactDialogWidth(320.dp, 360.dp, 500.dp) <= 240.dp)
        assertEquals(320.dp, compactDialogWidth(320.dp, 800.dp, 1000.dp))
    }
}
