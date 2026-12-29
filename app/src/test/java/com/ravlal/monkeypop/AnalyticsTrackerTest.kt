package com.ravlal.monkeypop

import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsTrackerTest {

    @Test
    fun allEventKeysAreValidAndUnique() {
        val keys = FirebaseAnalyticsEvents.Event.entries.map { it.key }
        assertEquals("Duplicate Firebase event keys detected", keys.size, keys.toSet().size)
        keys.forEach { key ->
            assertTrue("Invalid Firebase event key: '$key'", AnalyticsTracker.isValidFirebaseKey(key))
        }
    }

    @Test
    fun allParameterKeysAreValidAndUnique() {
        val keys = FirebaseAnalyticsEvents.Parameter.entries.map { it.key }
        assertEquals("Duplicate Firebase parameter keys detected", keys.size, keys.toSet().size)
        keys.forEach { key ->
            assertTrue("Invalid Firebase parameter key: '$key'", AnalyticsTracker.isValidFirebaseKey(key))
        }
    }

    @Test
    fun isValidFirebaseKeyRejectsReservedAndInvalidNames() {
        assertFalse(AnalyticsTracker.isValidFirebaseKey("firebase_event"))
        assertFalse(AnalyticsTracker.isValidFirebaseKey("google_event"))
        assertFalse(AnalyticsTracker.isValidFirebaseKey("ga_event"))
        assertFalse(AnalyticsTracker.isValidFirebaseKey("UpperCase"))
        assertFalse(AnalyticsTracker.isValidFirebaseKey("1starts_with_digit"))
        assertFalse(AnalyticsTracker.isValidFirebaseKey("a".repeat(41)))
        assertTrue(AnalyticsTracker.isValidFirebaseKey("a".repeat(40)))
        assertTrue(AnalyticsTracker.isValidFirebaseKey("level_won"))
    }

    @Test
    fun sanitizeParamValueNormalizesTypesAndDropsInvalidValues() {
        assertNull(AnalyticsTracker.sanitizeParamValue(null))
        assertNull(AnalyticsTracker.sanitizeParamValue(""))
        assertNull(AnalyticsTracker.sanitizeParamValue("   "))
        assertNull(AnalyticsTracker.sanitizeParamValue(Double.NaN))
        assertNull(AnalyticsTracker.sanitizeParamValue(Float.POSITIVE_INFINITY))
        assertEquals(42L, AnalyticsTracker.sanitizeParamValue(42))
        assertEquals(99L, AnalyticsTracker.sanitizeParamValue(99L))
        assertEquals(3.5, AnalyticsTracker.sanitizeParamValue(3.5))
        assertEquals("true", AnalyticsTracker.sanitizeParamValue(true))
        assertEquals("false", AnalyticsTracker.sanitizeParamValue(false))
        assertEquals("level_won", AnalyticsTracker.sanitizeParamValue(FirebaseAnalyticsEvents.Event.LEVEL_WON))
        assertEquals("hello", AnalyticsTracker.sanitizeParamValue("  hello  "))
        val longText = "x".repeat(150)
        assertEquals(100, (AnalyticsTracker.sanitizeParamValue(longText) as String).length)
    }

    @Test
    fun analyticsDefaultMatchesBuildVariant() {
        val expectedEnabled = !BuildConfig.DEBUG
        assertEquals(expectedEnabled, BuildConfig.ANALYTICS_ENABLED)
        assertEquals(expectedEnabled, AnalyticsTracker.isEnabled)
    }
}
