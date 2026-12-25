package com.ravlal.monkeypop

import com.ravlal.monkeypop.services.cloud.CloudSavePolicy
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
}
