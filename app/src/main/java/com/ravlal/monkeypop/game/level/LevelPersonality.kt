package com.ravlal.monkeypop.game.level

import com.ravlal.monkeypop.game.bubble.BoardSnapshot
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.generated.GeneratedLevelCatalog

data class ColorChallenge(val color: BubbleColor, val shotLimit: Int) {
    val description: String get() = "Clear ${color.name.lowercase()} in $shotLimit shots • +100 score"
}

/** Uses the authored mechanic and board, without changing level generation. */
object LevelPersonality {
    fun name(level: MyLevel): String = when {
        level.isTimed -> "Quick Thinker"
        level.mLevelType?.isCollect == true -> "Rescue Route"
        level.mLevelType?.hasMovingLauncher == true -> "Moving Aim"
        level.mLevelType?.hasDoubleShooter == true -> "Double Tactics"
        level.mLevelType == LevelType.LOCKED -> "Break the Ice"
        level.mLevelType == LevelType.OBSTACLE -> "Obstacle Path"
        level.mBubble.count { it in "rybgpk" } > 90 -> "Deep Board"
        else -> "Precision Pop"
    }

    fun challenge(level: MyLevel, board: BoardSnapshot): ColorChallenge? {
        val type = level.mLevelType ?: return null
        if (level.mLevel <= GeneratedLevelCatalog.COUNT || level.mLevel % 10 != 0 ||
            type.isCollect || type.isBalance || type == LevelType.KEY_COLLECTION ||
            type == LevelType.COLOR_RELAY || type == LevelType.PULSE_WAVE || level.mMove < 8) return null
        val index = (0..5).filter { board.counts[it] in 3..maxOf(10, board.occupied / 3) &&
            board.exposed[it] > 0 }.maxWithOrNull(compareBy<Int> { board.exposed[it] * 10 / board.counts[it] }
            .thenBy { (it + level.mLevel) % 6 }) ?: return null
        return ColorChallenge(BubbleColor.entries[index], maxOf(4, level.mMove * 2 / 3))
    }
}
