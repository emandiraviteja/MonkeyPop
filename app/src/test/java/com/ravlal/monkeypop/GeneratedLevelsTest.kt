package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.level.GeneratedLevels
import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.level.MyLevel
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeneratedLevelsTest {
    private fun template() = MyLevel(1).apply {
        mLevelType = LevelType.POP_BUBBLE
        mBubble = "rrryyybbbbb" + "rrryyybbbb0"
        mPlayer = "rybryb"
        mTarget = mBubble.count { it != '0' }
    }

    private fun generate(number: Int): MyLevel {
        val seed = number.toLong() * 6364136223846793005L + 1442695040888963407L
        return GeneratedLevels.create(number, template(), Random(seed))
    }

    @Test fun generatedBoardsAreDeterministicAndBounded() {
        val signatures = HashSet<String>()
        for (number in 1..10_000) {
            val level = generate(number)
            assertEquals(level.mBubble, generate(number).mBubble)
            assertEquals(level.mPlayer, generate(number).mPlayer)
            assertEquals(0, level.mBubble.length % 11)
            assertEquals(level.mTarget, level.mBubble.count { it != '0' })
            assertTrue(level.mPlayer.all { it in level.mBubble })
            assertTrue(level.mBubble.chunked(11).filterIndexed { i, _ -> i % 2 == 1 }.all { it.last() == '0' })
            signatures.add(level.mBubble)
        }
        assertTrue(signatures.size > 100)
        assertEquals(Int.MAX_VALUE - 10, generate(Int.MAX_VALUE - 10).mLevel)
    }

    @Test fun collectionTargetAndMechanicsArePreserved() {
        val source = template().apply {
            mLevelType = LevelType.COLLECT_ITEM
            mBubble = "rrrxxxbbbbb" + "rrryyybbbb0"
            mTarget = 3
        }
        val generated = GeneratedLevels.create(2001, source, Random(42))
        assertEquals(LevelType.COLLECT_ITEM, generated.mLevelType)
        assertEquals(3, generated.mTarget)
        assertEquals(3, generated.mBubble.count { it == 'x' })
    }
}
