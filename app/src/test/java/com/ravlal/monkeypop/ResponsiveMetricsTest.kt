package com.ravlal.monkeypop

import androidx.compose.ui.unit.dp
import com.ravlal.monkeypop.ui.dialogs.compactDialogWidth
import com.ravlal.monkeypop.ui.theme.calculateMonkeyPopDimens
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
        val smallPhone = compactDialogWidth(320.dp, 320.dp, 568.dp)
        assertTrue(smallPhone in 272.dp..290.dp)

        val shortWindow = compactDialogWidth(320.dp, 360.dp, 500.dp)
        assertTrue(shortWindow in 280.dp..324.dp)

        val landscapePhone = compactDialogWidth(320.dp, 800.dp, 360.dp)
        assertTrue(landscapePhone in 360.dp..410.dp)

        val tablet = compactDialogWidth(320.dp, 800.dp, 1000.dp)
        assertTrue(tablet in 380.dp..460.dp)
    }
}
