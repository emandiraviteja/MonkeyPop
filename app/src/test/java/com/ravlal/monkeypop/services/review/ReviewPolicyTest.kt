package com.ravlal.monkeypop.services.review

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewPolicyTest {

    private val dayMs = 24L * 60L * 60L * 1000L

    @Test
    fun firstAttempt_requiresLevel10AndThreeStars() {
        assertFalse(ReviewPolicy.shouldPrompt(level = 9, stars = 3, attempts = 0, lastPromptedLevel = 0, lastPromptedAtMs = 0L, nowMs = 100L * dayMs))
        assertFalse(ReviewPolicy.shouldPrompt(level = 10, stars = 2, attempts = 0, lastPromptedLevel = 0, lastPromptedAtMs = 0L, nowMs = 100L * dayMs))
        assertTrue(ReviewPolicy.shouldPrompt(level = 10, stars = 3, attempts = 0, lastPromptedLevel = 0, lastPromptedAtMs = 0L, nowMs = 100L * dayMs))
    }

    @Test
    fun subsequentAttempt_enforcesBothCooldownAndLevelGap() {
        val lastAt = 100L * dayMs
        // Too soon
        assertFalse(ReviewPolicy.shouldPrompt(level = 40, stars = 3, attempts = 1, lastPromptedLevel = 10, lastPromptedAtMs = lastAt, nowMs = lastAt + 29L * dayMs))
        // Not enough level progress
        assertFalse(ReviewPolicy.shouldPrompt(level = 29, stars = 3, attempts = 1, lastPromptedLevel = 10, lastPromptedAtMs = lastAt, nowMs = lastAt + 45L * dayMs))
        // Both met
        assertTrue(ReviewPolicy.shouldPrompt(level = 30, stars = 3, attempts = 1, lastPromptedLevel = 10, lastPromptedAtMs = lastAt, nowMs = lastAt + 30L * dayMs))
    }

    @Test
    fun lifetimeCap_stopsAfterThreeAttempts() {
        val lastAt = 100L * dayMs
        assertFalse(ReviewPolicy.shouldPrompt(level = 200, stars = 3, attempts = 3, lastPromptedLevel = 50, lastPromptedAtMs = lastAt, nowMs = lastAt + 365L * dayMs))
    }

    @Test
    fun storeUris_formatPackageProperly() {
        assertEquals("market://details?id=com.ravlal.monkeypop", ReviewPolicy.marketUri("com.ravlal.monkeypop"))
        assertEquals("https://play.google.com/store/apps/details?id=com.ravlal.monkeypop", ReviewPolicy.webStoreUri("com.ravlal.monkeypop"))
    }
}
