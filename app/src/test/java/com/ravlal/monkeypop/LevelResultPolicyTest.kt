package com.ravlal.monkeypop

import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.repository.LevelResultPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelResultPolicyTest {
    @Test fun firstClearMilestoneAddsBonusAndProgressOnce() {
        val before = UserProfileEntity(coins = 50, currentLevel = 10)
        val result = LevelResultPolicy.apply(before, null, level = 10, stars = 2, score = 400)

        val expected = UserProfileEntity.LEVEL_WIN_REWARD + UserProfileEntity.LEVEL_MILESTONE_BONUS
        assertEquals(expected, result.coinReward)
        assertTrue(result.firstClear)
        assertTrue(result.milestoneReached)
        assertEquals(50 + expected, result.profile.coins)
        assertEquals(11, result.profile.currentLevel)
        assertEquals(1, result.profile.completedLevels)
        assertEquals(2, result.profile.totalStars)
        assertEquals(400L, result.profile.totalScore)
    }

    @Test fun replayOnlyImprovesBestStarsAndScoreWithoutCoinsOrDuplicateProgress() {
        val before = UserProfileEntity(coins = 63, currentLevel = 11, completedLevels = 1,
            totalStars = 2, totalScore = 400)
        val result = LevelResultPolicy.apply(before,
            com.ravlal.monkeypop.data.local.LevelProgress(10, 2, 400),
            level = 10, stars = 3, score = 650)

        assertEquals(0, result.coinReward)
        assertFalse(result.firstClear)
        assertFalse(result.milestoneReached)
        assertEquals(63, result.profile.coins)
        assertEquals(1, result.profile.completedLevels)
        assertEquals(3, result.profile.totalStars)
        assertEquals(650L, result.profile.totalScore)
        assertEquals(3, result.progress.stars)
        assertEquals(650, result.progress.score)
    }

    @Test fun replayWithLowerResultIsIdempotent() {
        val before = UserProfileEntity(coins = 63, currentLevel = 11, completedLevels = 1,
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
        assertEquals(UserProfileEntity.LEVEL_WIN_REWARD, result.coinReward)
        assertTrue(result.firstClear)
        assertFalse(result.milestoneReached)
        assertEquals(1, result.profile.completedLevels)
    }

    @Test fun finalLevelClearAndReplayCapCurrentLevelAtTotalLevels() {
        val total = UserProfileEntity.TOTAL_LEVELS
        val before = UserProfileEntity(coins = 100, currentLevel = total, completedLevels = total - 1)
        val firstClear = LevelResultPolicy.apply(before, null, level = total, stars = 2, score = 1500)
        assertEquals(total, firstClear.profile.currentLevel)
        assertEquals(total, firstClear.profile.completedLevels)

        val replay = LevelResultPolicy.apply(
            firstClear.profile,
            firstClear.progress,
            level = total,
            stars = 3,
            score = 2200
        )
        assertEquals(total, replay.profile.currentLevel)
        assertEquals(total, replay.profile.completedLevels)
        assertEquals(0, replay.coinReward)
        assertEquals(3, replay.progress.stars)
        assertEquals(2200, replay.progress.score)
    }
}
