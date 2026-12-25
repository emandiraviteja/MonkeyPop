package com.ravlal.monkeypop.game.bubble

import kotlin.math.sqrt

/** First point where a swept shot circle touches a board bubble. */
internal object ShotGeometry {
    fun entryDistance(
        startX: Double, startY: Double,
        dx: Double, dy: Double, length: Double,
        centerX: Double, centerY: Double, reach: Double
    ): Double? {
        if (length < 0.0 || reach <= 0.0) return null
        val bx = centerX - startX
        val by = centerY - startY
        val along = bx * dx + by * dy
        val across = bx * dy - by * dx
        val chord = reach * reach - across * across
        if (chord < 0.0) return null
        val half = sqrt(chord)
        if (along + half < 0.0 || along - half > length) return null
        return (along - half).coerceAtLeast(0.0)
    }
}
