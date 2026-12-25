package com.ravlal.monkeypop

import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.repository.LevelResultPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelResultPolicyTest {
    @Test fun firstClearPaysTwoAndAddsProgressOnce() {
        val before = UserProfileEntity(coins = 50, currentLevel = 10)
        val result = LevelResultPolicy.apply(before, null, level = 10, stars = 2, score = 400)

        assertEquals(2, result.coinReward)
        assertTrue(result.firstClear)
        assertTrue(result.milestoneReached)
        assertEquals(52, result.profile.coins)
        assertEquals(11, result.profile.currentLevel)
        assertEquals(1, result.profile.completedLevels)
        assertEquals(2, result.profile.totalStars)
        assertEquals(400L, result.profile.totalScore)
    }

    @Test fun replayOnlyImprovesBestStarsAndScoreWithoutCoinsOrDuplicateProgress() {
        val before = UserProfileEntity(coins = 52, currentLevel = 11, completedLevels = 1,
            totalStars = 2, totalScore = 400)
        val result = LevelResultPolicy.apply(before,
            com.ravlal.monkeypop.data.local.LevelProgress(10, 2, 400),
            level = 10, stars = 3, score = 650)

        assertEquals(0, result.coinReward)
        assertFalse(result.firstClear)
        assertFalse(result.milestoneReached)
        assertEquals(52, result.profile.coins)
        assertEquals(1, result.profile.completedLevels)
        assertEquals(3, result.profile.totalStars)
        assertEquals(650L, result.profile.totalScore)
        assertEquals(3, result.progress.stars)
        assertEquals(650, result.progress.score)
    }

    @Test fun replayWithLowerResultIsIdempotent() {
        val before = UserProfileEntity(coins = 52, currentLevel = 11, completedLevels = 1,
            totalStars = 3, totalScore = 650)
        val result = LevelResultPolicy.apply(before,
            com.ravlal.monkeypop.data.local.LevelProgress(10, 3, 650),
            level = 10, stars = 1, score = 200)

        assertEquals(0, result.coinReward)
        assertEquals(before.coins, result.profile.coins)
        assertEquals(before.completedLevels, result.profile.completedLevels)
        assertEquals(before.totalStars, result.profile.totalStars)
        assertEquals(before.totalScore, result.profile.totalScore)
        assertEquals(3, result.progress.stars)
        assertEquals(650, result.progress.score)
    }

    @Test fun nonMilestoneFirstClearKeepsFlatReward() {
        val result = LevelResultPolicy.apply(UserProfileEntity(), null, level = 11, stars = 0, score = 0)
        assertEquals(2, result.coinReward)
        assertTrue(result.firstClear)
        assertFalse(result.milestoneReached)
        assertEquals(1, result.profile.completedLevels)
    }
}
