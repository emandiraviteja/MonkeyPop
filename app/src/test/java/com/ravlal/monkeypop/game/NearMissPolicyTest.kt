package com.ravlal.monkeypop.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NearMissPolicyTest {

    @Test
    fun isNearMiss_usesModeSpecificThreshold() {
        assertFalse(NearMissPolicy.isNearMiss(0, isCollectOrKey = false))
        assertTrue(NearMissPolicy.isNearMiss(1, isCollectOrKey = false))
        assertTrue(NearMissPolicy.isNearMiss(6, isCollectOrKey = false))
        assertFalse(NearMissPolicy.isNearMiss(7, isCollectOrKey = false))

        assertTrue(NearMissPolicy.isNearMiss(3, isCollectOrKey = true))
        assertFalse(NearMissPolicy.isNearMiss(4, isCollectOrKey = true))
    }

    @Test
    fun dialogTitle_prioritizesAlmostThereOnNearMiss() {
        assertEquals("Almost There!", NearMissPolicy.dialogTitle(isNearMiss = true, extraTime = false))
        assertEquals("Almost There!", NearMissPolicy.dialogTitle(isNearMiss = true, extraTime = true))
        assertEquals("Extra Time!", NearMissPolicy.dialogTitle(isNearMiss = false, extraTime = true))
        assertEquals("Extra Moves!", NearMissPolicy.dialogTitle(isNearMiss = false, extraTime = false))
    }

    @Test
    fun badgeText_formatsSingularAndPluralCorrectly() {
        assertEquals("Only 1 bubble left!", NearMissPolicy.badgeText(1, isCollect = false, isKey = false))
        assertEquals("Only 4 bubbles left!", NearMissPolicy.badgeText(4, isCollect = false, isKey = false))
        assertNull(NearMissPolicy.badgeText(9, isCollect = false, isKey = false))

        assertEquals("Only 1 banana left!", NearMissPolicy.badgeText(1, isCollect = true, isKey = false))
        assertEquals("Only 2 bananas left!", NearMissPolicy.badgeText(2, isCollect = true, isKey = false))

        assertEquals("Only 1 key left!", NearMissPolicy.badgeText(1, isCollect = false, isKey = true))
        assertEquals("Only 3 keys left!", NearMissPolicy.badgeText(3, isCollect = false, isKey = true))
    }

    @Test
    fun watchAdButtonLabel_isExplicit() {
        assertEquals("Watch Ad +5", NearMissPolicy.watchAdButtonLabel(extraTime = false, extraMovesCount = 5))
        assertEquals("Watch Ad +5s", NearMissPolicy.watchAdButtonLabel(extraTime = true))
    }
}
