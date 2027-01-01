package com.ravlal.monkeypop.ui

import java.util.Locale

/** Compact economy values for a clean HUD (999 -> 1K, 100000 -> 100K). */
fun compactCount(value: Int): String {
    val amount = value.coerceAtLeast(0)
    return when {
        amount < 1_000 -> amount.toString()
        amount < 1_000_000 -> {
            val thousands = amount / 1_000f
            if (thousands < 10f) "${String.format(Locale.US, "%.1f", thousands).removeSuffix(".0")}K"
            else "${amount / 1_000}K"
        }
        else -> {
            val millions = amount / 1_000_000f
            if (millions < 10f) "${String.format(Locale.US, "%.1f", millions).removeSuffix(".0")}M"
            else "${amount / 1_000_000}M"
        }
    }
}
