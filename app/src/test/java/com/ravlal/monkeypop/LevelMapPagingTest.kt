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
        val expectedCount = ((UserProfileEntity.TOTAL_LEVELS - 1) % LevelMapPaging.LEVELS_PER_PAGE) + 1
        assertEquals(expectedCount, range.count())
        assertEquals(range, LevelMapPaging.range(Int.MAX_VALUE))
    }

    @Test
    fun largeChapterLabelsShrinkToFitSmallMapSelector() {
        assertEquals(17f, LevelMapPaging.labelFontSizeSp("1–10".length), 0f)
        assertTrue(LevelMapPaging.labelFontSizeSp("2147483631–2147483637".length) >= 9f)
        assertTrue(LevelMapPaging.labelFontSizeSp(20) < LevelMapPaging.labelFontSizeSp(10))
    }

    @Test
    fun resolvePageAdvancesWhenNewChapterUnlocksEvenWithStaleSavedPage() {
        // Returning to MapScreen after clearing Level 10: saved state still holds page 0.
        assertEquals(
            1,
            LevelMapPaging.resolvePage(
                savedPage = 0,
                savedUnlockedPage = 0,
                currentUnlockedPage = 1,
                maxPage = 1
            )
        )
        // Cloud restore jumping ahead to chapter 3.
        assertEquals(
            2,
            LevelMapPaging.resolvePage(
                savedPage = 0,
                savedUnlockedPage = 1,
                currentUnlockedPage = 2,
                maxPage = 2
            )
        )
    }

    @Test
    fun resolvePagePreservesBrowsedPageWhileUnlockedChapterIsUnchanged() {
        assertEquals(
            0,
            LevelMapPaging.resolvePage(
                savedPage = 0,
                savedUnlockedPage = 1,
                currentUnlockedPage = 1,
                maxPage = 1
            )
        )
        assertEquals(
            3,
            LevelMapPaging.resolvePage(
                savedPage = 3,
                savedUnlockedPage = 0,
                currentUnlockedPage = 0,
                maxPage = 6
            )
        )
        // Clamps out-of-range restored page safely.
        assertEquals(
            1,
            LevelMapPaging.resolvePage(
                savedPage = 5,
                savedUnlockedPage = 1,
                currentUnlockedPage = 1,
                maxPage = 1
            )
        )
    }
}
