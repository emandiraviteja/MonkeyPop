package com.ravlal.monkeypop.game.level

import com.ravlal.monkeypop.R

enum class LevelTutorial {
    DOUBLE_SHOOTER, KEY_COLLECTION,
    SHOOT_BUBBLE,
    BOUNCE_BUBBLE,
    SWITCH_BUBBLE,
    COLLECT_ITEMS,
    COLOR_BUBBLE,
    FIRE_BUBBLE,
    BOMB_BUBBLE,
    LOCKED_BUBBLE,
    OBSTACLE_BUBBLE;

    val stringId: Int
        get() = when (this) {
            DOUBLE_SHOOTER -> R.string.txt_tutorial_double_shooter
            KEY_COLLECTION -> R.string.txt_tutorial_keys
            SHOOT_BUBBLE -> R.string.txt_tutorial_shoot
            BOUNCE_BUBBLE -> R.string.txt_tutorial_bounce
            SWITCH_BUBBLE -> R.string.txt_tutorial_switch
            COLLECT_ITEMS -> R.string.txt_tutorial_collect_item
            COLOR_BUBBLE -> R.string.txt_tutorial_color_ball
            FIRE_BUBBLE -> R.string.txt_tutorial_fireball
            BOMB_BUBBLE -> R.string.txt_tutorial_bomb
            LOCKED_BUBBLE -> R.string.txt_tutorial_locked_bubble
            OBSTACLE_BUBBLE -> R.string.txt_tutorial_obstacle_bubble
        }

    val drawableId: Int
        get() = when (this) {
            DOUBLE_SHOOTER -> R.drawable.tutorial_switch
            KEY_COLLECTION -> R.drawable.key_icon
            SHOOT_BUBBLE -> R.drawable.tutorial_shoot
            BOUNCE_BUBBLE -> R.drawable.tutorial_bounce
            SWITCH_BUBBLE -> R.drawable.tutorial_switch
            COLLECT_ITEMS -> R.drawable.tutorial_collect_items
            COLOR_BUBBLE -> R.drawable.tutorial_color_bubble
            FIRE_BUBBLE -> R.drawable.tutorial_fire_bubble
            BOMB_BUBBLE -> R.drawable.tutorial_bomb_bubble
            LOCKED_BUBBLE -> R.drawable.tutorial_locked_bubble
            OBSTACLE_BUBBLE -> R.drawable.tutorial_obstacle_bubble
        }
}
