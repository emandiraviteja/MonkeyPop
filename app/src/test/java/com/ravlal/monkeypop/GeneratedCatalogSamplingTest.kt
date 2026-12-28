package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.bubble.type.LargeItemBubble
import com.ravlal.monkeypop.game.level.BoardConnectivity
import com.ravlal.monkeypop.game.level.GeneratedLevels
import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.level.MyLevel
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeneratedCatalogSamplingTest {
    @Test fun generatedCatalogSampleKeepsObjectivesConnectedAndVaried() {
        val templates = LevelCatalogTestLoader.loadAll().map { raw ->
            MyLevel(raw.number).apply {
                setLevelType(raw.levelType)
                mTarget = raw.target
                mPlayer = raw.player
                mBubble = raw.board
                mTimeLimitSeconds = raw.timeLimitSeconds
                mAimPercent = raw.aimPercent
            }
        }
        val silhouettes = HashSet<String>()
        val types = HashSet<LevelType>()
        for (number in 2231..3230) {
            val random = Random(number.toLong() * 6364136223846793005L + 1442695040888963407L)
            var template: MyLevel
            do { template = templates[random.nextInt(templates.size)] }
            while (template.mLevelType?.isBalance == true)
            val generated = GeneratedLevels.create(number, template, random)
            val board = generated.mBubble
            assertTrue("Floating generated board $number", BoardConnectivity.isConnected(board))
            assertTrue("Shooter color absent in $number", generated.mPlayer.all { it in board })
            assertEquals(if (generated.mLevelType?.hasDoubleShooter == true) generated.mPlayer.length / 2
                else generated.mPlayer.length, generated.mMove)
            if (generated.mLevelType?.isCollect == true) {
                assertEquals(generated.mTarget, board.count { it == 'x' } +
                    board.count { it == 'X' } * LargeItemBubble.ITEMS_PER_BUBBLE)
            } else if (generated.mLevelType == LevelType.KEY_COLLECTION) {
                assertEquals(generated.mTarget, board.count { it != '0' })
            } else {
                assertEquals(generated.mTarget, board.count { it in "rybgpk" })
            }
            silhouettes.add(board.map { if (it == '0') '0' else '1' }.joinToString(""))
            generated.mLevelType?.let(types::add)
        }
        assertTrue("Generated outlines repeat too often: ${silhouettes.size}", silhouettes.size >= 850)
        assertTrue("Too few mechanics: ${types.size}", types.size >= 15)
    }
}
