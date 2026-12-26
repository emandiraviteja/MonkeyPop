package com.ravlal.monkeypop

import com.ravlal.monkeypop.services.cloud.CloudProgressMerger
import com.ravlal.monkeypop.services.cloud.CloudSavePolicy
import com.ravlal.monkeypop.services.cloud.CloudSyncBackoff
import org.junit.Assert.assertEquals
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
}
