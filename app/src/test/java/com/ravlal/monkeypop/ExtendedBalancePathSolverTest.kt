package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.level.MyLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies BalancePathSolver and GeneratedWinningPathValidator across the 7 extended mechanics:
 * ticking_bomb, chameleon, bomb_chameleon, key_collection, portal_pair, moving_gate, and ice_shell.
 */
class ExtendedBalancePathSolverTest {

    private fun level(
        number: Int,
        type: LevelType,
        rows: List<String>,
        player: String,
        target: Int = rows.joinToString("").count { it in "rybgpk" }
    ) = MyLevel(number).apply {
        mLevelType = type
        mBubble = rows.joinToString("")
        mPlayer = player
        mTarget = target
        mMove = player.length
    }

    @Test fun tickingBombInitializesAndFailsOnExpiryInEarlyTier() {
        val board = listOf(
            "000rrrrr000",
            "000yyyy0000",
            "000bbbb0000",
            "000gggg0000"
        )
        // L301: bomb expiry is instant loss (startTimer = 7).
        val early = level(301, LevelType.TICKING_BOMB, board, "rrrrrrrr")
        val initial = BalancePathSolver.inspectExtended(early, emptyList())!!
        assertEquals(2, initial.activeBombs)
        assertEquals(7, initial.minBombTimer)
        assertFalse(initial.lost)

        // Shooting slot 0 on row 0 far from the bombs lets them tick down to 0 and explode.
        val afterExpiry = BalancePathSolver.inspectExtended(early, List(8) { 0 to false })!!
        assertTrue("Expected L301 ticking bomb expiry to lose", afterExpiry.lost)
    }

    @Test fun tickingBombAppliesMovePenaltyInLateTier() {
        val board = listOf(
            "000rrrrr000",
            "000yyyy0000",
            "000bbbb0000",
            "000gggg0000"
        )
        // L401: bomb expiry applies -3 moves per explosion instead of instant failure.
        val late = level(401, LevelType.TICKING_BOMB, board, "rrrrrrrrrr")
        val initial = BalancePathSolver.inspectExtended(late, emptyList())!!
        assertEquals(2, initial.activeBombs)
        val afterSeven = BalancePathSolver.inspectExtended(late, List(7) { 0 to false })!!
        assertFalse("L401 bomb should penalize moves instead of instant fail", afterSeven.lost)
        // 7 shots spent + 3 move penalty from the first bomb exploding at timer 7.
        assertEquals(0, afterSeven.remainingMoves)
    }

    @Test fun tickingBombCompactBoardIsSolvableThroughValidator() {
        val board = listOf(
            "0000rr00000",
            "0000yy00000",
            "0000bb00000"
        )
        val lv = level(301, LevelType.TICKING_BOMB, board, "bbyyrr")
        val result = GeneratedWinningPathValidator.search(lv, beamWidth = 24)
        assertTrue("Expected solvable ticking_bomb board, got $result",
            result is GeneratedWinningPathValidator.Result.Candidate)
    }

    @Test fun chameleonShiftsColorsAcrossTurnsAndSolves() {
        val board = listOf(
            "000rrrrr000",
            "000yyyy0000",
            "000bbbb0000",
            "000gggg0000"
        )
        val lv = level(331, LevelType.CHAMELEON, board, "yyyyyy")
        val start = BalancePathSolver.inspectExtended(lv, emptyList())!!
        assertTrue("Expected chameleons to spawn", start.chameleons > 0)
        val afterTurn = BalancePathSolver.inspectExtended(lv, listOf(0 to false))!!
        val changed = start.board.indices.count {
            start.board[it] != '0' && start.board[it] != afterTurn.board[it] && it / 11 >= 2
        }
        assertTrue("Expected chameleon cell(s) to shift color after a turn", changed > 0)

        val compact = level(331, LevelType.CHAMELEON, listOf("0000rr00000", "0000rr00000"), "rrrr")
        val result = GeneratedWinningPathValidator.search(compact, beamWidth = 16)
        assertTrue("Expected solvable chameleon board, got $result",
            result is GeneratedWinningPathValidator.Result.Candidate)
    }

    @Test fun bombChameleonCombinesBothMechanicsAndSolvesCompactBoard() {
        val board = listOf(
            "000rrrrr000",
            "000yyyy0000",
            "000bbbb0000",
            "000gggg0000"
        )
        val lv = level(361, LevelType.BOMB_CHAMELEON, board, "rrrrrr")
        val start = BalancePathSolver.inspectExtended(lv, emptyList())!!
        assertTrue("Expected active bombs", start.activeBombs > 0)
        assertTrue("Expected chameleons", start.chameleons > 0)

        val compact = level(361, LevelType.BOMB_CHAMELEON, listOf("0000rr00000", "0000bb00000"), "bbrr")
        val result = GeneratedWinningPathValidator.search(compact, beamWidth = 16)
        assertTrue("Expected solvable bomb_chameleon board, got $result",
            result is GeneratedWinningPathValidator.Result.Candidate)
    }

    @Test fun keyCollectionUnlocksGateAndDropsFloaters() {
        val board = listOf(
            "0000rr00000",
            "0000z000000",
            "0000Z000000",
            "0000bb00000"
        )
        val target = board.joinToString("").count { it != '0' }
        val lv = level(601, LevelType.KEY_COLLECTION, board, "rrr", target = target)
        val start = BalancePathSolver.inspectExtended(lv, emptyList())!!
        assertEquals(1, start.keysRemaining)

        val result = GeneratedWinningPathValidator.search(lv, beamWidth = 16)
        assertTrue("Expected solvable key_collection board, got $result",
            result is GeneratedWinningPathValidator.Result.Candidate)
        val path = (result as GeneratedWinningPathValidator.Result.Candidate).shots
        val end = BalancePathSolver.inspectExtended(lv, path)!!
        assertEquals(0, end.keysRemaining)
        assertTrue(end.won)
    }

    @Test fun portalPairSolvesThroughValidator() {
        val board = listOf(
            "0000rr00000",
            "0000bb00000"
        )
        val lv = level(661, LevelType.PORTAL_PAIR, board, "bbrr")
        val result = GeneratedWinningPathValidator.search(lv, beamWidth = 24)
        assertTrue("Expected solvable portal_pair board, got $result",
            result is GeneratedWinningPathValidator.Result.Candidate)
    }

    @Test fun movingGateCyclesOpenSlotAndDestroysWoodOnAdjacentShot() {
        val board = listOf(
            "0000oo00000",
            "0000rr00000"
        )
        val lv = level(681, LevelType.MOVING_GATE, board, "bbbbb")
        val start = BalancePathSolver.inspectExtended(lv, emptyList())!!
        assertEquals(-1, start.gateOpenIndex)
        val afterOne = BalancePathSolver.inspectExtended(lv, listOf(0 to false))!!
        assertEquals(0, afterOne.gateOpenIndex)
        val afterTwo = BalancePathSolver.inspectExtended(lv, listOf(0 to false, 0 to false))!!
        assertEquals(1, afterTwo.gateOpenIndex)

        val result = GeneratedWinningPathValidator.search(lv, beamWidth = 24)
        assertTrue("Expected solvable moving_gate board, got $result",
            result is GeneratedWinningPathValidator.Result.Candidate)
    }

    @Test fun iceShellCracksBeforePoppingAndSolvesCompactBoard() {
        val board = listOf(
            "0000rr00000",
            "0000rr00000",
            "0000rr00000"
        )
        val lv = level(16, LevelType.ICE_SHELL, board, "rrrrrr")
        val start = BalancePathSolver.inspectExtended(lv, emptyList())!!
        assertTrue("Expected ice shells placed by IceShellRules", start.iceRemaining > 0)

        val result = GeneratedWinningPathValidator.search(lv, beamWidth = 16)
        assertTrue("Expected solvable ice_shell board, got $result",
            result is GeneratedWinningPathValidator.Result.Candidate)
        val path = (result as GeneratedWinningPathValidator.Result.Candidate).shots
        val end = BalancePathSolver.inspectExtended(lv, path)!!
        assertEquals(0, end.iceRemaining)
        assertTrue(end.won)
    }

    @Test fun validatorRejectsInvalidExtendedConfigurations() {
        // key_collection missing gate 'Z'.
        val missingGate = level(601, LevelType.KEY_COLLECTION, listOf("0000rz00000"), "rr", target = 2)
        assertEquals(
            GeneratedWinningPathValidator.Result.UnsupportedMechanic,
            GeneratedWinningPathValidator.search(missingGate)
        )
        // moving_gate missing obstacle gate 'o'.
        val missingObstacle = level(681, LevelType.MOVING_GATE, listOf("0000rr00000"), "rr")
        assertEquals(
            GeneratedWinningPathValidator.Result.UnsupportedMechanic,
            GeneratedWinningPathValidator.search(missingObstacle)
        )
        // Unsupported type (not in extended set) stays UnsupportedMechanic.
        val magnet = level(701, LevelType.MAGNET_ZONES, listOf("0000rr00000"), "rr")
        assertEquals(
            GeneratedWinningPathValidator.Result.UnsupportedMechanic,
            GeneratedWinningPathValidator.search(magnet)
        )
        assertNotNull(BalancePathSolver.inspectExtended(
            level(681, LevelType.MOVING_GATE, listOf("0000o000000", "0000rr00000"), "rr"),
            emptyList()
        ))
    }
}
