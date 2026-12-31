package com.ravlal.monkeypop

import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.services.cloud.CloudProgressMerger
import com.ravlal.monkeypop.services.cloud.CloudRestoreGuard
import com.ravlal.monkeypop.services.cloud.CloudSavePolicy
import com.ravlal.monkeypop.services.cloud.CloudSyncBackoff
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudSavePolicyTest {
    @Test
    fun reinstallWithCloudSaveRequiresPlayerChoice() {
        assertEquals(
            CloudSavePolicy.Decision.ASK_TO_RESTORE,
            CloudSavePolicy.decide(true, true, "fresh-device", "existing-cloud", null)
        )
    }

    @Test
    fun emptyCloudUploadsLocalAndMatchingCopiesSync() {
        assertEquals(
            CloudSavePolicy.Decision.UPLOAD_LOCAL,
            CloudSavePolicy.decide(false, true, "local", "", null)
        )
        assertEquals(
            CloudSavePolicy.Decision.SYNCHRONIZED,
            CloudSavePolicy.decide(true, false, "same", "same", "same")
        )
    }

    @Test
    fun remoteOnlyChangeRestoresButConcurrentChangesConflict() {
        assertEquals(
            CloudSavePolicy.Decision.RESTORE_REMOTE,
            CloudSavePolicy.decide(true, false, "base", "remote-new", "base")
        )
        assertEquals(
            CloudSavePolicy.Decision.CONFLICT,
            CloudSavePolicy.decide(true, false, "local-new", "remote-new", "base")
        )
    }

    @Test
    fun missingPreviouslyKnownCloudSaveIsConflict() {
        assertEquals(
            CloudSavePolicy.Decision.CONFLICT,
            CloudSavePolicy.decide(false, false, "local", "", "known-cloud")
        )
    }

    @Test
    fun syncBackoffResetsOnSuccessAndCapsOnRepeatedFailures() {
        assertEquals(CloudSyncBackoff.BASE_INTERVAL_MS, CloudSyncBackoff.nextDelayMs(true, 5))
        assertEquals(60_000L, CloudSyncBackoff.nextDelayMs(false, 0))
        assertEquals(120_000L, CloudSyncBackoff.nextDelayMs(false, 1))
        assertEquals(240_000L, CloudSyncBackoff.nextDelayMs(false, 2))
        assertEquals(480_000L, CloudSyncBackoff.nextDelayMs(false, 3))
        assertEquals(CloudSyncBackoff.MAX_INTERVAL_MS, CloudSyncBackoff.nextDelayMs(false, 4))
        assertEquals(CloudSyncBackoff.MAX_INTERVAL_MS, CloudSyncBackoff.nextDelayMs(false, 20))
    }

    @Test
    fun monotonicMergerKeepsMaxScoresAndUnionsSeenTutorials() {
        val mergedScores = CloudProgressMerger.mergeMaxIntMap(
            mapOf("1" to 500, "2" to 900),
            mapOf("2" to 1200, "3" to 300)
        )
        assertEquals(mapOf("1" to 500, "2" to 1200, "3" to 300), mergedScores)
        assertEquals(
            listOf(-2, -1, 1, 5, 10),
            CloudProgressMerger.mergeSeenTutorials(listOf(5, -1, 1), listOf(-2, 1, 10))
        )
    }

    @Test
    fun isFreshIgnoresOnboardingAndTutorialsButDetectsProgress() {
        val freshWithOnboarding = UserProfileEntity(
            playerName = "Ravi",
            profileNameSet = true,
            seenTutorialsJson = "[-1,1]",
            musicEnabled = false,
            soundEnabled = false
        )
        assertTrue(CloudRestoreGuard.isFresh(freshWithOnboarding))
        assertFalse(CloudRestoreGuard.isFresh(freshWithOnboarding.copy(currentLevel = 2)))
        assertFalse(CloudRestoreGuard.isFresh(freshWithOnboarding.copy(completedLevels = 1)))
        assertFalse(CloudRestoreGuard.isFresh(freshWithOnboarding.copy(coins = UserProfileEntity.INITIAL_COINS + 10)))
        assertFalse(CloudRestoreGuard.isFresh(freshWithOnboarding.copy(dailyStartDay = 20000L)))
        assertFalse(CloudRestoreGuard.isFresh(freshWithOnboarding.copy(wheelLastSpinTime = 1234L)))
    }

    @Test
    fun hasSameRestoreStateIgnoresMetadataAndPrefsButBlocksConcurrentEconomyOrProgress() {
        val base = UserProfileEntity(createdAt = 100L, updatedAt = 100L)
        val metadataChanged = base.copy(
            updatedAt = 999L,
            playerName = "Ravi",
            profileNameSet = true,
            musicEnabled = false,
            soundEnabled = false,
            reducedMotionEnabled = true,
            colorAssistEnabled = true,
            lives = 3,
            livesMillisLeft = 5000L,
            seenTutorialsJson = "[1]",
            integrityHash = "abc"
        )
        assertTrue(CloudRestoreGuard.hasSameRestoreState(base, metadataChanged))
        assertFalse(CloudRestoreGuard.hasSameRestoreState(base, base.copy(coins = base.coins + 50)))
        assertFalse(CloudRestoreGuard.hasSameRestoreState(base, base.copy(currentLevel = 2)))
        assertFalse(CloudRestoreGuard.hasSameRestoreState(base, base.copy(completedLevels = 1)))
        assertFalse(CloudRestoreGuard.hasSameRestoreState(base, base.copy(colorBalls = base.colorBalls + 1)))
        assertFalse(CloudRestoreGuard.hasSameRestoreState(base, base.copy(dailyClaimedMask = 1)))
        assertFalse(CloudRestoreGuard.hasSameRestoreState(base, base.copy(wheelAdSpinsUsed = 1)))
        assertFalse(CloudRestoreGuard.hasSameRestoreState(base, base.copy(missionClaimedMask = 1)))
        assertFalse(CloudRestoreGuard.hasSameRestoreState(base, base.copy(missionActiveDay = 20_815L)))
    }
}
