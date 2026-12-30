package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.GameAttemptCheckpoint
import com.ravlal.monkeypop.game.GameAttemptCheckpointCodec
import com.ravlal.monkeypop.game.bubble.BubbleCheckpointCell
import com.ravlal.monkeypop.game.bubble.BubbleSystemCheckpoint
import com.ravlal.monkeypop.game.player.SmartBallProviderCheckpoint
import com.ravlal.monkeypop.game.player.BubbleQueueCheckpoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class GameAttemptCheckpointCodecTest {
    private fun sample() = GameAttemptCheckpoint(
        level = 77,
        board = BubbleSystemCheckpoint(
            rows = List(3) { row -> List(11) { col -> BubbleCheckpointCell(0, (row + col) % 6, 0, false, false) } },
            root = 1, mechanicShots = 6, gravityMovesDown = false, gravityOffset = 1.5f,
            gateOpenIndex = 2, relayOffset = 1, keysRemaining = 0, keyGateOpened = true, launcherStop = 4,
            sapNonPopStreak = 2, sapLastShotPopped = true
        ),
        queue = BubbleQueueCheckpoint(
            listOf(1, 4), 18, 0,
            SmartBallProviderCheckpoint(listOf(1, 4), IntArray(6) { it }, 12, 7, 4, 1, 0,
                42_000, 30, -1, 0, 123456789L)
        ),
        moves = 11, score = 320, collected = 5, remainingMillis = 25_400, timedRunning = true,
        activePlayMillis = 7_000, challengeResolved = false, challengeInitialMoves = 20,
        challengeColor = 3, challengeShotLimit = 4, coinOfferAvailable = false, adOfferAvailable = true
    )

    @Test fun roundTripKeepsBoardQueueAndAttemptCounters() {
        val expected = sample()
        val actual = GameAttemptCheckpointCodec.decode(GameAttemptCheckpointCodec.encode(expected), 77)
        assertEquals(expected.level, actual.level)
        assertEquals(expected.board, actual.board)
        assertEquals(expected.queue.colors, actual.queue.colors)
        assertEquals(expected.queue.remaining, actual.queue.remaining)
        assertEquals(expected.queue.strategyState.recent, actual.queue.strategyState.recent)
        assertEquals(expected.moves, actual.moves)
        assertEquals(expected.score, actual.score)
        assertEquals(expected.collected, actual.collected)
        assertEquals(expected.remainingMillis, actual.remainingMillis)
        assertEquals(expected.challengeColor, actual.challengeColor)
        assertEquals(expected.coinOfferAvailable, actual.coinOfferAvailable)
        assertEquals(expected.adOfferAvailable, actual.adOfferAvailable)
    }

    @Test fun wrongLevelAndCorruptPayloadAreRejected() {
        val encoded = GameAttemptCheckpointCodec.encode(sample())
        assertThrows(IllegalArgumentException::class.java) { GameAttemptCheckpointCodec.decode(encoded, 78) }
        assertThrows(IllegalArgumentException::class.java) { GameAttemptCheckpointCodec.decode("bad!", 77) }
        assertThrows(IllegalArgumentException::class.java) { GameAttemptCheckpointCodec.decode("", 77) }
        assertThrows(IllegalArgumentException::class.java) {
            GameAttemptCheckpointCodec.decode("A".repeat(200_000), 77)
        }
    }

    @Test fun normalCellFlagsRoundTripSapIceChameleonAndBombTimer() {
        val flags = com.ravlal.monkeypop.game.bubble.Bubble.encodeNormalCheckpointFlags(
            hasSap = true,
            hasIceShell = true,
            isChameleon = true,
            bombTimer = 9
        )
        val cell = BubbleCheckpointCell(0, 2, flags, discover = false, decoyRevealed = false)
        val expected = sample().let { s ->
            s.copy(board = s.board.copy(rows = List(3) { List(11) { cell } }))
        }
        val actual = GameAttemptCheckpointCodec.decode(GameAttemptCheckpointCodec.encode(expected), 77)
        val decodedFlags = actual.board.rows[0][0].flags
        assertEquals(flags, decodedFlags)
        assertEquals(true, decodedFlags and com.ravlal.monkeypop.game.bubble.Bubble.SAP_CHECKPOINT_FLAG != 0)
        assertEquals(true, decodedFlags and com.ravlal.monkeypop.game.bubble.Bubble.ICE_CHECKPOINT_FLAG != 0)
        assertEquals(true, com.ravlal.monkeypop.game.bubble.Bubble.decodeChameleonCheckpointFlag(decodedFlags))
        assertEquals(9, com.ravlal.monkeypop.game.bubble.Bubble.decodeBombTimerCheckpointFlag(decodedFlags))

        val plainFlags = com.ravlal.monkeypop.game.bubble.Bubble.encodeNormalCheckpointFlags(false, false, false, -1)
        assertEquals(0, plainFlags)
        assertEquals(false, com.ravlal.monkeypop.game.bubble.Bubble.decodeChameleonCheckpointFlag(plainFlags))
        assertEquals(-1, com.ravlal.monkeypop.game.bubble.Bubble.decodeBombTimerCheckpointFlag(plainFlags))
    }
}
