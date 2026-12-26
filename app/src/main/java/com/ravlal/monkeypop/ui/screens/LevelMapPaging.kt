package com.ravlal.monkeypop.ui.screens

import com.ravlal.monkeypop.data.local.UserProfileEntity

internal object LevelMapPaging {
    const val LEVELS_PER_PAGE = 10

    fun pageFor(level: Int): Int =
        (level.coerceIn(1, UserProfileEntity.TOTAL_LEVELS) - 1) / LEVELS_PER_PAGE

    fun maxPage(currentLevel: Int, debugLevels: Boolean): Int =
        if (debugLevels) pageFor(UserProfileEntity.TOTAL_LEVELS) else pageFor(currentLevel)

    fun range(page: Int): IntRange {
        val safePage = page.coerceIn(0, pageFor(UserProfileEntity.TOTAL_LEVELS))
        val first = safePage.toLong() * LEVELS_PER_PAGE + 1
        val last = (first + LEVELS_PER_PAGE - 1).coerceAtMost(UserProfileEntity.TOTAL_LEVELS.toLong())
        return first.toInt()..last.toInt()
    }

    fun isUnlocked(level: Int, currentLevel: Int, debugLevels: Boolean): Boolean =
        level in 1..UserProfileEntity.TOTAL_LEVELS &&
            (debugLevels || level <= currentLevel.coerceIn(1, UserProfileEntity.TOTAL_LEVELS))

    fun resolvePage(
        savedPage: Int,
        savedUnlockedPage: Int,
        currentUnlockedPage: Int,
        maxPage: Int
    ): Int {
        val safeMax = maxPage.coerceAtLeast(0)
        return if (currentUnlockedPage != savedUnlockedPage) {
            currentUnlockedPage.coerceIn(0, safeMax)
        } else {
            savedPage.coerceIn(0, safeMax)
        }
    }

    fun labelFontSizeSp(labelLength: Int): Float =
        (17f * 13f / labelLength.coerceAtLeast(1)).coerceIn(9f, 17f)
}
