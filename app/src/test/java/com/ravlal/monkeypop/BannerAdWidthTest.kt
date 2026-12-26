package com.ravlal.monkeypop

import com.ravlal.monkeypop.ui.components.resolveBannerWidthDp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BannerAdWidthTest {

    @Test
    fun narrowViewportBelowMinimumReturnsNullInsteadOfOverflowing() {
        assertNull(resolveBannerWidthDp(0))
        assertNull(resolveBannerWidthDp(120))
        assertNull(resolveBannerWidthDp(179))
    }

    @Test
    fun narrowSplitScreenAndFoldableWidthsArePreservedWithoutForcing320() {
        assertEquals(180, resolveBannerWidthDp(180))
        assertEquals(280, resolveBannerWidthDp(280))
        assertEquals(319, resolveBannerWidthDp(319))
    }

    @Test
    fun standardAndTabletWidthsPassThroughUnchanged() {
        assertEquals(320, resolveBannerWidthDp(320))
        assertEquals(412, resolveBannerWidthDp(412))
        assertEquals(840, resolveBannerWidthDp(840))
    }
}
