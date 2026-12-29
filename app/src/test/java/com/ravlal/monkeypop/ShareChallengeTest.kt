package com.ravlal.monkeypop

import com.ravlal.monkeypop.services.share.ShareChallenge
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareChallengeTest {
    @Test
    fun levelWinMessageIncludesLevelFormattedScoreStarsAndLink() {
        val threeStar = ShareChallenge.levelWinMessage(level = 50, score = 12450, stars = 3)
        assertTrue(threeStar.contains("Level 50"))
        assertTrue(threeStar.contains("3 stars"))
        assertTrue(threeStar.contains("12,450"))
        assertTrue(threeStar.contains(ShareChallenge.PLAY_STORE_URL))

        val twoStar = ShareChallenge.levelWinMessage(level = 7, score = 800, stars = 2)
        assertTrue(twoStar.contains("Level 7"))
        assertFalse(twoStar.contains("3 stars"))
        assertTrue(twoStar.contains("800"))
        assertTrue(twoStar.contains(ShareChallenge.PLAY_STORE_URL))
    }

    @Test
    fun profileMessageHandlesSingularAndMasteryCounts() {
        val single = ShareChallenge.profileMessage(completedLevels = 1, totalStars = 1, threeStarLevels = 0)
        assertTrue(single.contains("1 level "))
        assertTrue(single.contains("1 star."))
        assertFalse(single.contains("3-star"))
        assertTrue(single.contains(ShareChallenge.PLAY_STORE_URL))

        val many = ShareChallenge.profileMessage(completedLevels = 67, totalStars = 180, threeStarLevels = 40)
        assertTrue(many.contains("67 levels"))
        assertTrue(many.contains("180 stars"))
        assertTrue(many.contains("(40 3-star)"))
        assertTrue(many.contains(ShareChallenge.PLAY_STORE_URL))
    }
}
