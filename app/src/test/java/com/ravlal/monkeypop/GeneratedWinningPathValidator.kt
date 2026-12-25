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
        val basicType = level.mLevelType in setOf(LevelType.POP_BUBBLE, LevelType.COLLECT_ITEM)
        val symbolsSupported = board.all { it in "0rybgpkx" }
        val objectiveSupported = when (level.mLevelType) {
            LevelType.POP_BUBBLE -> board.count { it in "rybgpk" } == level.mTarget
            LevelType.COLLECT_ITEM -> board.count { it == 'x' } == level.mTarget
            else -> false
        }
        if (!basicType || !symbolsSupported || !objectiveSupported || level.isTimed ||
            level.mAimPercent != 100 || board.isEmpty() || board.length % 11 != 0 ||
            board.length > 11 * 40 ||
            level.mMove <= 0 || beamWidth <= 0
        ) return Result.UnsupportedMechanic
        val shots = BalancePathSolver.solveAdaptive(level, beamWidth)
        return if (shots != null && BalancePathSolver.replayAdaptive(level, shots)) {
            Result.Candidate(shots)
        } else Result.NoPathWithinBudget
    }
}
