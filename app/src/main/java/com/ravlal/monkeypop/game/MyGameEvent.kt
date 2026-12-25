package com.ravlal.monkeypop.game

import com.ravlal.ravlal_gameengine.event.GameEvent

enum class MyGameEvent : GameEvent {
    // Player input event
    SHOOT_BUBBLE,
    SWITCH_BUBBLE,

    // Bubble event
    BUBBLE_SHOT,
    BUBBLE_HIT,
    BUBBLE_POP,
    BUBBLE_CONSUMED,
    BUBBLE_RETURNED,
    BOARD_CLEARED,
    BOARD_BLOCKED,
    COLLECT_ITEM,
    CHALLENGE_COMPLETED,

    // Booster event
    BOOSTER_ADDED,
    BOOSTER_REMOVED,
    BOOSTER_SHOT,
    BOOSTER_CONSUMED,

    // Game lifecycle event
    GAME_WIN,
    GAME_OVER,
    EMIT_CONFETTI,
    SHOW_WIN_DIALOG,
    ADD_EXTRA_MOVE
}
