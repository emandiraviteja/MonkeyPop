package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.player.booster.BoosterToggleResult
import com.ravlal.monkeypop.game.player.booster.BoosterUseState
import com.ravlal.monkeypop.ui.state.ActiveBooster
import org.junit.Assert.assertEquals
import org.junit.Test

class BoosterUseStateTest {
    @Test fun zeroStockAndBusyLauncherCannotActivate() {
        val state = BoosterUseState()
        assertEquals(BoosterToggleResult.IGNORE,
            state.toggle(ActiveBooster.BOMB_BUBBLE, hasStock = false, canStart = true))
        assertEquals(BoosterToggleResult.IGNORE,
            state.toggle(ActiveBooster.BOMB_BUBBLE, hasStock = true, canStart = false))
        assertEquals(ActiveBooster.NONE, state.active)
    }

    @Test fun onlyOneBoosterCanBeSelectedAndSameBoosterCanBeCancelled() {
        val state = BoosterUseState()
        assertEquals(BoosterToggleResult.ACTIVATE,
            state.toggle(ActiveBooster.COLOR_BUBBLE, hasStock = true, canStart = true))
        assertEquals(BoosterToggleResult.IGNORE,
            state.toggle(ActiveBooster.FIRE_BUBBLE, hasStock = true, canStart = true))
        assertEquals(BoosterToggleResult.CANCEL,
            state.toggle(ActiveBooster.COLOR_BUBBLE, hasStock = false, canStart = false))
        assertEquals(ActiveBooster.NONE, state.active)
    }

    @Test fun consumingIsIdempotentAndReturnsExactlyOneInventoryItem() {
        val state = BoosterUseState()
        state.toggle(ActiveBooster.FIRE_BUBBLE, hasStock = true, canStart = true)
        assertEquals(ActiveBooster.FIRE_BUBBLE, state.consume())
        assertEquals(ActiveBooster.NONE, state.consume())
    }
}
