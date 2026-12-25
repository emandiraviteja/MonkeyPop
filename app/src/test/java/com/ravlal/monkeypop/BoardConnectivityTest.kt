package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.level.BoardConnectivity
import com.ravlal.monkeypop.game.level.GeneratedLevels
import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.level.MyLevel
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardConnectivityTest {
    @Test fun repairsFloatingItemWithoutMovingTheObjective() {
        val board = "rrr00000000" + "00000000000" + "000x0000000"
        assertFalse(BoardConnectivity.isConnected(board))
        val repaired = BoardConnectivity.repair(board)
        assertEquals(1, repaired.added)
        assertEquals(board.indexOf('x'), repaired.board.indexOf('x'))
        assertTrue(BoardConnectivity.isConnected(repaired.board))
        val secondPass = BoardConnectivity.repair(repaired.board)
        assertEquals(repaired.board, secondPass.board)
        assertEquals(0, secondPass.added)
    }

    @Test fun generatedLevelRepairsFloatingTemplateAndKeepsTargetsConsistent() {
        val source = MyLevel(1).apply {
            mLevelType = LevelType.POP_BUBBLE
            mBubble = "rrr00000000" + "00000000000" + "000b0000000"
            mPlayer = "rbrbrb"
            mMove = mPlayer.length
            mTarget = 4
        }
        val generated = GeneratedLevels.create(2231, source, Random(13))
        assertTrue(BoardConnectivity.isConnected(generated.mBubble))
        assertEquals(generated.mBubble.count { it in "rybgpk" }, generated.mTarget)
        assertTrue(generated.mBubble.chunked(11).filterIndexed { row, _ -> row % 2 == 1 }
            .all { it.last() == '0' })
    }
}
