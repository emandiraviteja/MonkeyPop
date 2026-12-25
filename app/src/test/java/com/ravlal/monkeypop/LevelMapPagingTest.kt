package com.ravlal.monkeypop

import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.ui.screens.LevelMapPaging
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelMapPagingTest {
    @Test
    fun chaptersAreTenLevelsAndCurrentLevelOpensItsChapter() {
        assertEquals(1..10, LevelMapPaging.range(0))
        assertEquals(11..20, LevelMapPaging.range(1))
        assertEquals(0, LevelMapPaging.pageFor(10))
        assertEquals(1, LevelMapPaging.pageFor(11))
        assertEquals(6, LevelMapPaging.pageFor(62))
    }

    @Test
    fun releaseCannotNavigatePastUnlockedChapterButDebugCan() {
        assertEquals(6, LevelMapPaging.maxPage(62, false))
        assertEquals(LevelMapPaging.pageFor(UserProfileEntity.TOTAL_LEVELS), LevelMapPaging.maxPage(62, true))
        assertTrue(LevelMapPaging.isUnlocked(62, 62, false))
        assertFalse(LevelMapPaging.isUnlocked(63, 62, false))
        assertTrue(LevelMapPaging.isUnlocked(63, 62, true))
    }

    @Test
    fun finalChapterClampsWithoutIntegerOverflow() {
        val last = LevelMapPaging.pageFor(UserProfileEntity.TOTAL_LEVELS)
        val range = LevelMapPaging.range(last)
        assertEquals(UserProfileEntity.TOTAL_LEVELS, range.last)
        assertEquals(7, range.count())
        assertEquals(range, LevelMapPaging.range(Int.MAX_VALUE))
    }

    @Test
    fun largeChapterLabelsShrinkToFitSmallMapSelector() {
        assertEquals(17f, LevelMapPaging.labelFontSizeSp("1–10".length), 0f)
        assertTrue(LevelMapPaging.labelFontSizeSp("2147483631–2147483637".length) >= 9f)
        assertTrue(LevelMapPaging.labelFontSizeSp(20) < LevelMapPaging.labelFontSizeSp(10))
    }
}
