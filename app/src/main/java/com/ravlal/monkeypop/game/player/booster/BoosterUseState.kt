package com.ravlal.monkeypop.game.player.booster

import com.ravlal.monkeypop.ui.state.ActiveBooster

internal enum class BoosterToggleResult { ACTIVATE, CANCEL, IGNORE }

/** Owns the one-booster-at-a-time and consume-once rules. */
internal class BoosterUseState {
    var active: ActiveBooster = ActiveBooster.NONE
        private set

    fun toggle(booster: ActiveBooster, hasStock: Boolean, canStart: Boolean): BoosterToggleResult {
        if (booster == ActiveBooster.NONE) return BoosterToggleResult.IGNORE
        if (active == booster) {
            active = ActiveBooster.NONE
            return BoosterToggleResult.CANCEL
        }
        if (active != ActiveBooster.NONE || !hasStock || !canStart) return BoosterToggleResult.IGNORE
        active = booster
        return BoosterToggleResult.ACTIVATE
    }

    fun consume(): ActiveBooster = active.also { active = ActiveBooster.NONE }
}
