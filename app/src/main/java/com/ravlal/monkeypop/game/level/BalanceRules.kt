package com.ravlal.monkeypop.game.level

import kotlin.math.abs

/** Column 5 is neutral. Counts use fixed board columns throughout the attempt. */
internal object BalanceRules {
    fun difference(left: Int, right: Int): Int = abs(left - right)
    fun isWarning(left: Int, right: Int, limit: Int): Boolean = difference(left, right) in 2 until limit
    fun isLost(left: Int, right: Int, limit: Int): Boolean = difference(left, right) >= limit
}
