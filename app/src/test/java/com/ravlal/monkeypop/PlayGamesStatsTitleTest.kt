package com.ravlal.monkeypop

import com.ravlal.monkeypop.services.cloud.PlayGamesStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayGamesStatsTitleTest {
    @Test fun milestonesAreStrictlyIncreasingAndUnique() {
        val levels = PlayGamesStats.LEVEL_MILESTONES.map { it.level }
        assertEquals(20, levels.size)
        assertTrue(levels.zipWithNext().all { (a, b) -> a < b })
        assertEquals(20, PlayGamesStats.LEVEL_MILESTONES.map { it.title }.toSet().size)
    }

    @Test fun titleForCompletedLevelsMatchesPlayGamesAchievements() {
        assertEquals("Jungle Explorer", PlayGamesStats.titleForCompletedLevels(0))
        assertEquals("First Pop", PlayGamesStats.titleForCompletedLevels(1))
        assertEquals("First Pop", PlayGamesStats.titleForCompletedLevels(2))
        assertEquals("Triple Threat", PlayGamesStats.titleForCompletedLevels(3))
        assertEquals("Bubble Explorer", PlayGamesStats.titleForCompletedLevels(10))
        assertEquals("Treehouse Master", PlayGamesStats.titleForCompletedLevels(50))
        assertEquals("Jungle Legend", PlayGamesStats.titleForCompletedLevels(100))
        assertEquals("Temple Guardian", PlayGamesStats.titleForCompletedLevels(300))
        assertEquals("Halfway Sovereign", PlayGamesStats.titleForCompletedLevels(600))
        assertEquals("Emerald Monarch", PlayGamesStats.titleForCompletedLevels(750))
        assertEquals("Thousand Pop King", PlayGamesStats.titleForCompletedLevels(1000))
        assertEquals("Eternal Jungle Master", PlayGamesStats.titleForCompletedLevels(2000))
        assertEquals("Eternal Jungle Master", PlayGamesStats.titleForCompletedLevels(5000))
    }

    @Test fun resolveDisplayPlayerNameRespectsCustomNameAndFallsBackToGamerTag() {
        assertEquals(
            "Ravi",
            PlayGamesStats.resolveDisplayPlayerName("Ravi", hasCustomName = true, gamerDisplayName = "MonkeyKing99")
        )
        assertEquals(
            "MonkeyKing99",
            PlayGamesStats.resolveDisplayPlayerName("Player", hasCustomName = false, gamerDisplayName = "MonkeyKing99")
        )
        assertEquals(
            "MonkeyKing99",
            PlayGamesStats.resolveDisplayPlayerName("", hasCustomName = true, gamerDisplayName = "  MonkeyKing99  ")
        )
        assertEquals(
            "Player",
            PlayGamesStats.resolveDisplayPlayerName("Player", hasCustomName = false, gamerDisplayName = null)
        )
        assertEquals(
            "Player",
            PlayGamesStats.resolveDisplayPlayerName("Player", hasCustomName = false, gamerDisplayName = "   ")
        )
    }

    @Test fun eligibleAchievementResIdsIncludesAllStarAndThreeStarThresholds() {
        assertEquals(12, PlayGamesStats.STAR_ACHIEVEMENTS.size)
        assertEquals(10, PlayGamesStats.THREE_STAR_ACHIEVEMENTS.size)
        assertTrue(PlayGamesStats.STAR_ACHIEVEMENTS.map { it.first }.zipWithNext().all { (a, b) -> a < b })
        assertTrue(PlayGamesStats.THREE_STAR_ACHIEVEMENTS.map { it.first }.zipWithNext().all { (a, b) -> a < b })

        val none = PlayGamesStats.eligibleAchievementResIds(completedLevels = 0, totalStars = 0, threeStarLevels = 0)
        assertTrue(none.isEmpty())

        val partial = PlayGamesStats.eligibleAchievementResIds(completedLevels = 20, totalStars = 50, threeStarLevels = 10)
        assertTrue(R.string.achievement_star_spark in partial)
        assertFalse(R.string.achievement_star_collector in partial)
        assertTrue(R.string.achievement_perfectionist in partial)
        assertFalse(R.string.achievement_precision_pro in partial)

        val mid = PlayGamesStats.eligibleAchievementResIds(completedLevels = 600, totalStars = 1600, threeStarLevels = 500)
        assertTrue(R.string.achievement_star_keeper in mid)
        assertFalse(R.string.achievement_star_champion in mid)
        assertTrue(R.string.achievement_master_of_stars in mid)
        assertFalse(R.string.achievement_crown_collector in mid)

        val maxed = PlayGamesStats.eligibleAchievementResIds(completedLevels = 2000, totalStars = 6000, threeStarLevels = 2000)
        assertEquals(42, maxed.size)
        assertTrue(R.string.achievement_galaxy_of_stars in maxed)
        assertTrue(R.string.achievement_supreme_perfection in maxed)
    }

    @Test fun nextStarGoalPicksClosestUpcomingMilestone() {
        val start = PlayGamesStats.nextStarGoal(totalStars = 0, threeStarLevels = 0)
        assertEquals("Star Spark", start?.title)
        assertEquals(50, start?.target)
        assertFalse(start?.isThreeStarGoal ?: true)

        // 156/250 (62.4%) 3-star is closer than 532/1000 (53.2%) total stars
        val closerThreeStar = PlayGamesStats.nextStarGoal(totalStars = 532, threeStarLevels = 156)
        assertEquals("Flawless Climber", closerThreeStar?.title)
        assertEquals(250, closerThreeStar?.target)
        assertTrue(closerThreeStar?.isThreeStarGoal ?: false)
        assertEquals(94, closerThreeStar?.remaining)

        // 480/500 (96%) total stars is closer than 120/250 (48%) 3-star
        val closerTotal = PlayGamesStats.nextStarGoal(totalStars = 480, threeStarLevels = 120)
        assertEquals("Star Hunter", closerTotal?.title)
        assertEquals(500, closerTotal?.target)
        assertFalse(closerTotal?.isThreeStarGoal ?: true)
        assertEquals(20, closerTotal?.remaining)

        // All maxed returns null
        assertEquals(null, PlayGamesStats.nextStarGoal(totalStars = 6000, threeStarLevels = 2000))
    }
}
