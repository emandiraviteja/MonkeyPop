package com.ravlal.monkeypop

import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.services.update.ReleaseNotesCatalog
import com.ravlal.monkeypop.services.update.UpdatePromptPolicy
import com.ravlal.monkeypop.services.update.WhatsNewPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePolicyTest {

    @Test fun whatsNewSilentOnBrandNewFreshInstall() {
        val freshProfile = UserProfileEntity()
        assertFalse(WhatsNewPolicy.hasExistingPlayerData(freshProfile))
        assertFalse(
            WhatsNewPolicy.shouldShow(
                lastSeenVersionCode = 0,
                currentVersionCode = 13,
                hasExistingPlayerData = false
            )
        )
    }

    @Test fun whatsNewShowsOnceOnV12ToV13UpgradeForExistingPlayers() {
        val existingProfile = UserProfileEntity(completedLevels = 5, totalStars = 12)
        assertTrue(WhatsNewPolicy.hasExistingPlayerData(existingProfile))
        assertTrue(
            WhatsNewPolicy.shouldShow(
                lastSeenVersionCode = 0,
                currentVersionCode = 13,
                hasExistingPlayerData = true
            )
        )
        // Once acknowledged, never repeats for the same version
        assertFalse(
            WhatsNewPolicy.shouldShow(
                lastSeenVersionCode = 13,
                currentVersionCode = 13,
                hasExistingPlayerData = true
            )
        )
    }

    @Test fun whatsNewShowsOnFutureUpgradesAndIgnoresDowngrades() {
        assertTrue(
            WhatsNewPolicy.shouldShow(
                lastSeenVersionCode = 13,
                currentVersionCode = 14,
                hasExistingPlayerData = false
            )
        )
        assertFalse(
            WhatsNewPolicy.shouldShow(
                lastSeenVersionCode = 14,
                currentVersionCode = 13,
                hasExistingPlayerData = true
            )
        )
        assertFalse(
            WhatsNewPolicy.shouldShow(
                lastSeenVersionCode = 0,
                currentVersionCode = 0,
                hasExistingPlayerData = true
            )
        )
    }

    @Test fun releaseNotesCatalogContainsCuratedV13NotesAndSafeFallback() {
        val v13 = ReleaseNotesCatalog.forVersion(versionCode = 13, versionName = "1.0.0.13")
        assertEquals(13, v13.versionCode)
        assertEquals("1.0.0.13", v13.versionName)
        assertEquals(5, v13.items.size)
        assertTrue(v13.items.all { it.title.isNotBlank() && it.description.isNotBlank() })

        val fallback = ReleaseNotesCatalog.forVersion(versionCode = 999, versionName = "9.9.9")
        assertTrue(fallback.items.isNotEmpty())
    }

    @Test fun updatePromptRespectsSessionAnd24HourCooldown() {
        val t0 = 1_000_000L
        // First time seeing v14 -> show
        assertTrue(
            UpdatePromptPolicy.shouldPromptForUpdate(
                availableVersionCode = 14,
                dismissedVersionCode = 0,
                dismissedAtMs = 0L,
                nowMs = t0,
                dismissedThisSession = false
            )
        )
        // Dismissed this session -> hide
        assertFalse(
            UpdatePromptPolicy.shouldPromptForUpdate(
                availableVersionCode = 14,
                dismissedVersionCode = 14,
                dismissedAtMs = t0,
                nowMs = t0 + 1_000L,
                dismissedThisSession = true
            )
        )
        // Next session within 24h -> still cooling down
        assertFalse(
            UpdatePromptPolicy.shouldPromptForUpdate(
                availableVersionCode = 14,
                dismissedVersionCode = 14,
                dismissedAtMs = t0,
                nowMs = t0 + UpdatePromptPolicy.DISMISS_COOLDOWN_MS - 1_000L,
                dismissedThisSession = false
            )
        )
        // After 24h -> show again
        assertTrue(
            UpdatePromptPolicy.shouldPromptForUpdate(
                availableVersionCode = 14,
                dismissedVersionCode = 14,
                dismissedAtMs = t0,
                nowMs = t0 + UpdatePromptPolicy.DISMISS_COOLDOWN_MS + 1_000L,
                dismissedThisSession = false
            )
        )
        // Newer version v15 bypasses cooldown for v14 immediately
        assertTrue(
            UpdatePromptPolicy.shouldPromptForUpdate(
                availableVersionCode = 15,
                dismissedVersionCode = 14,
                dismissedAtMs = t0,
                nowMs = t0 + 5_000L,
                dismissedThisSession = true
            )
        )
        // Invalid version code never prompts
        assertFalse(
            UpdatePromptPolicy.shouldPromptForUpdate(
                availableVersionCode = 0,
                dismissedVersionCode = 0,
                dismissedAtMs = 0L,
                nowMs = t0,
                dismissedThisSession = false
            )
        )
    }

    @Test fun updateDownloadProgressHandlesBoundsSafely() {
        assertNull(UpdatePromptPolicy.downloadProgress(bytesDownloaded = 50, totalBytesToDownload = 0))
        assertNull(UpdatePromptPolicy.downloadProgress(bytesDownloaded = -1, totalBytesToDownload = 100))
        assertEquals(0.64f, UpdatePromptPolicy.downloadProgress(64, 100)!!, 0.001f)
        assertEquals(1.0f, UpdatePromptPolicy.downloadProgress(150, 100)!!, 0.001f)
    }

    @Test fun restartPromptHonorsSessionDismissal() {
        assertTrue(UpdatePromptPolicy.shouldPromptRestart(dismissedRestartThisSession = false))
        assertFalse(UpdatePromptPolicy.shouldPromptRestart(dismissedRestartThisSession = true))
    }

    @Test fun formatTargetVersionLabelMatchesTrailingVersionCodeOrFallsBack() {
        assertEquals(
            "v1.0.0.14",
            UpdatePromptPolicy.formatTargetVersionLabel(
                currentVersionName = "1.0.0.13",
                currentVersionCode = 13,
                targetVersionCode = 14
            )
        )
        assertEquals(
            "v1.0.0.15",
            UpdatePromptPolicy.formatTargetVersionLabel(
                currentVersionName = "v1.0.0.14",
                currentVersionCode = 14,
                targetVersionCode = 15
            )
        )
        assertEquals(
            "v15",
            UpdatePromptPolicy.formatTargetVersionLabel(
                currentVersionName = "1.1.0",
                currentVersionCode = 14,
                targetVersionCode = 15
            )
        )
    }
}
