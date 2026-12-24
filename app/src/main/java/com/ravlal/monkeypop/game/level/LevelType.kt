package com.ravlal.monkeypop.game.level

import com.ravlal.monkeypop.R

enum class LevelType {
    POP_BUBBLE,
    COLLECT_ITEM;

    val targetDrawableId: Int
        get() = when (this) {
            POP_BUBBLE -> R.drawable.target_pop
            COLLECT_ITEM -> R.drawable.tutorial_collect_items
        }

    val animalDrawableId: Int
        get() = when (this) {
            POP_BUBBLE -> R.drawable.monkey_target_pop
            COLLECT_ITEM -> R.drawable.tutorial_collect_items
        }

    val targetStringId: Int
        get() = when (this) {
            POP_BUBBLE -> R.string.txt_level_type_pop
            COLLECT_ITEM -> R.string.txt_level_type_collect
        }
}
