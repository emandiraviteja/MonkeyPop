package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.bubble.BoardSnapshot
import com.ravlal.monkeypop.game.level.LevelPersonality
import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.monkeypop.generated.GeneratedLevelCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LevelPersonalityTest {
    private val board = BoardSnapshot(
        intArrayOf(8, 7, 0, 5, 0, 0),
        intArrayOf(2, 3, 0, 1, 0, 0),
        intArrayOf(5, 3, 0, 1, 0, 0),
        IntArray(6), 20, 6
    )

    @Test fun occasionalGeneratedChallengeHasReachableBoardColorAndShotLimit() {
        val number = (GeneratedLevelCatalog.COUNT / 10 + 1) * 10
        val level = MyLevel(number).apply { mLevelType = LevelType.POP_BUBBLE; mMove = 20 }
        val challenge = LevelPersonality.challenge(level, board)
        assertNotNull(challenge)
        assertEquals(13, challenge!!.shotLimit)
        assertEquals(5, board.exposed[challenge.color.ordinal])
        assertNull(LevelPersonality.challenge(MyLevel(number + 1).apply {
            mLevelType = LevelType.POP_BUBBLE; mMove = 20
        }, board))
    }

    @Test fun existingAuthoredAndBalanceLevelsKeepTheirOriginalObjectives() {
        assertNull(LevelPersonality.challenge(MyLevel(1).apply {
            mLevelType = LevelType.POP_BUBBLE; mMove = 20
        }, board))
        val number = (GeneratedLevelCatalog.COUNT / 10 + 1) * 10
        assertNull(LevelPersonality.challenge(MyLevel(number).apply {
            mLevelType = LevelType.BALANCE_SCALES; mMove = 20
        }, board))
    }
}
