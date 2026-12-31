package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.level.MyLevel

/** Reference-grid search. A path is a candidate until replayed in the live game. */
internal object GeneratedWinningPathValidator {
    sealed interface Result {
        data class Candidate(val shots: List<Pair<Int, Boolean>>) : Result
        data object NoPathWithinBudget : Result
        data object UnsupportedMechanic : Result
    }

    fun search(level: MyLevel, beamWidth: Int = 64): Result {
        val board = level.mBubble.filterNot(Char::isWhitespace)
        val type = level.mLevelType
        val isExtended = BalancePathSolver.isExtendedType(type)
        val supportedType = type in setOf(LevelType.POP_BUBBLE, LevelType.COLLECT_ITEM) || isExtended
        val allowedSymbols = when {
            type == LevelType.KEY_COLLECTION -> "0rybgpkRYBGPKozZ"
            isExtended -> "0rybgpkRYBGPKox"
            else -> "0rybgpkx"
        }
        val symbolsSupported = board.all { it in allowedSymbols }
        val objectiveSupported = when (type) {
            LevelType.POP_BUBBLE -> board.count { it in "rybgpk" } == level.mTarget
            LevelType.COLLECT_ITEM -> board.count { it == 'x' } == level.mTarget
            LevelType.KEY_COLLECTION ->
                board.any { it == 'z' } && board.any { it == 'Z' } && board.count { it != '0' } == level.mTarget
            LevelType.MOVING_GATE ->
                board.any { it == 'o' } && board.count { it in "rybgpk" } == level.mTarget
            LevelType.TICKING_BOMB,
            LevelType.CHAMELEON,
            LevelType.BOMB_CHAMELEON,
            LevelType.PORTAL_PAIR,
            LevelType.ICE_SHELL ->
                board.count { it in "rybgpk" } == level.mTarget && level.mTarget > 0
            else -> false
        }
        if (!supportedType || !symbolsSupported || !objectiveSupported || level.isTimed ||
            level.mAimPercent != 100 || board.isEmpty() || board.length % 11 != 0 ||
            board.length > 11 * 40 ||
            level.mMove <= 0 || beamWidth <= 0
        ) return Result.UnsupportedMechanic
        val shots = if (isExtended) {
            BalancePathSolver.solveExtended(level, beamWidth)
        } else {
            BalancePathSolver.solveAdaptive(level, beamWidth)
        }
        val replayed = shots != null && if (isExtended) {
            BalancePathSolver.replayExtended(level, shots)
        } else {
            BalancePathSolver.replayAdaptive(level, shots)
        }
        return if (replayed) Result.Candidate(shots) else Result.NoPathWithinBudget
    }
}
