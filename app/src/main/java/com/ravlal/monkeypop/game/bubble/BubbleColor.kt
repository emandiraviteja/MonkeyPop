package com.ravlal.monkeypop.game.bubble

import com.ravlal.monkeypop.R
import com.ravlal.ravlal_gameengine.Game

enum class BubbleColor {
    BLUE,
    RED,
    YELLOW,
    GREEN,
    PURPLE,
    PINK,
    BLANK,
    LOCKED,
    ITEM,
    LARGE_ITEM,
    OBSTACLE,
    LARGE_OBSTACLE,
    DUMMY;

    val drawableId: Int
        get() = when (this) {
            BLUE -> R.drawable.bubble_blue
            RED -> R.drawable.bubble_red
            YELLOW -> R.drawable.bubble_yellow
            GREEN -> R.drawable.bubble_green
            PURPLE -> R.drawable.bubble_purple
            PINK -> R.drawable.bubble_pink
            BLANK -> if (Game.getDebugMode()) R.drawable.bubble_blank_debug else R.drawable.bubble_blank
            LOCKED -> R.drawable.bubble_ice
            ITEM -> R.drawable.bubble_banana
            LARGE_ITEM -> R.drawable.bubble_large_banana
            OBSTACLE -> R.drawable.bubble_wood
            LARGE_OBSTACLE -> R.drawable.bubble_large_wood_01
            DUMMY -> R.drawable.bubble_blank
        }

    val aimingColor: Int
        get() = when (this) {
            BLUE -> 0xFF008CFF.toInt()
            RED -> 0xFFE81E25.toInt()
            YELLOW -> 0xFFFFB900.toInt()
            GREEN -> 0xFF7DD900.toInt()
            PURPLE -> 0xFF9C18F5.toInt()
            PINK -> 0xFFFF20AF.toInt()
            else -> android.graphics.Color.WHITE
        }

    val dotDrawableId: Int
        get() = when (this) {
            BLUE -> R.drawable.dot_blue
            RED -> R.drawable.dot_red
            YELLOW -> R.drawable.dot_yellow
            GREEN -> R.drawable.dot_green
            PURPLE, PINK -> R.drawable.dot_white
            else -> R.drawable.dot_blue
        }

    val scoreDrawableId: Int
        get() = when (this) {
            BLUE -> R.drawable.score_blue
            RED -> R.drawable.score_red
            YELLOW -> R.drawable.score_yellow
            GREEN -> R.drawable.score_green
            else -> R.drawable.score_blue
        }

    val bonusScoreDrawableId: Int
        get() = when (this) {
            BLUE -> R.drawable.bonus_score_blue
            RED -> R.drawable.bonus_score_red
            YELLOW -> R.drawable.bonus_score_yellow
            GREEN -> R.drawable.bonus_score_green
            else -> R.drawable.bonus_score_blue
        }

    val fireworkDrawableId: Int
        get() = when (this) {
            BLUE -> R.drawable.sparkle_blue
            RED -> R.drawable.sparkle_red
            YELLOW -> R.drawable.sparkle_yellow
            GREEN -> R.drawable.sparkle_green
            else -> R.drawable.sparkle_blue
        }
}
