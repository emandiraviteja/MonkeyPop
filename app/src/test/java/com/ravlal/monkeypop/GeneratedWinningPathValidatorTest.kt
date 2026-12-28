package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.level.GeneratedLevels
import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.level.MyLevel
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeneratedWinningPathValidatorTest {
    @Test fun simpleGeneratedPopBoardHasAReferenceWinningPath() {
        val template = MyLevel(1).apply {
            mLevelType = LevelType.POP_BUBBLE
            mBubble = "rrrrrrrrrrr" + "rrrrrrrrrr0"
            mPlayer = "rrrrrrrrrrrrrrrrrrrrrrrrrrrrrr"
            mTarget = 21
            mMove = mPlayer.length
        }
        val generated = GeneratedLevels.create(2231, template, Random(41))
        val result = GeneratedWinningPathValidator.search(generated)
        assertTrue("Expected a candidate winning path, got $result",
            result is GeneratedWinningPathValidator.Result.Candidate)
        val path = (result as GeneratedWinningPathValidator.Result.Candidate).shots
        assertTrue(path.size <= generated.mMove)
        assertTrue(BalancePathSolver.replayAdaptive(generated, path))
        assertTrue(!BalancePathSolver.replayAdaptive(generated, emptyList()))
    }

    @Test fun unsupportedMechanicsAreNotDeclaredSolvable() {
        val level = MyLevel(2232).apply {
            mLevelType = LevelType.MAGNET_ZONES
            mBubble = "rrr00000000"
            mPlayer = "rrrr"
            mMove = 4
        }
        assertEquals(GeneratedWinningPathValidator.Result.UnsupportedMechanic,
            GeneratedWinningPathValidator.search(level))
    }

    @Test fun insufficientMovesAreNotDeclaredSolvable() {
        val level = MyLevel(2233).apply {
            mLevelType = LevelType.POP_BUBBLE
            mBubble = "r0000000000"
            mPlayer = "r"
            mMove = 1
            mTarget = 1
        }
        assertEquals(GeneratedWinningPathValidator.Result.NoPathWithinBudget,
            GeneratedWinningPathValidator.search(level))
    }

    @Test fun collectionWinsWhenItemFallsEvenIfShotsRemain() {
        val level = MyLevel(2234).apply {
            mLevelType = LevelType.COLLECT_ITEM
            mBubble = "rr000000000" + "0x000000000"
            mPlayer = "rrrr"
            mMove = 4
            mTarget = 1
        }
        val result = GeneratedWinningPathValidator.search(level)
        assertTrue("Collection path missing: $result",
            result is GeneratedWinningPathValidator.Result.Candidate)
    }

    @Test fun sampledCollectBoardsHaveReferencePaths() {
        val byNumber = LevelCatalogTestLoader.loadAll().associateBy { it.number }
        for (number in listOf(101, 125, 150)) {
            val raw = byNumber.getValue(number)
            val level = MyLevel(number).apply {
                mLevelType = LevelType.COLLECT_ITEM
                mBubble = raw.board
                mPlayer = raw.player
                mTarget = raw.target
                mMove = mPlayer.length
            }
            val result = GeneratedWinningPathValidator.search(level, 12)
            assertTrue("No reference path for collect level $number: $result",
                result is GeneratedWinningPathValidator.Result.Candidate)
        }
    }
}
