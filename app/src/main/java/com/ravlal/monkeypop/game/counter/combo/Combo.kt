package com.ravlal.monkeypop.game.counter.combo

import com.ravlal.monkeypop.R

enum class Combo {
    WOW,
    GOOD,
    WONDERFUL;

    val drawableId: Int
        get() = when (this) {
            WOW -> R.drawable.text_wow
            GOOD -> R.drawable.text_good
            WONDERFUL -> R.drawable.text_wonderful
        }
}
