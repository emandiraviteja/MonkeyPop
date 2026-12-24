package com.ravlal.monkeypop.game.player.dot

import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.player.booster.FireBubble
import com.ravlal.ravlal_gameengine.Game

class FireDotSystem(fireBubble: FireBubble, game: Game) : DotSystem(fireBubble, game) {

    init {
        setDotBitmap(R.drawable.dot_fire)
    }
}
