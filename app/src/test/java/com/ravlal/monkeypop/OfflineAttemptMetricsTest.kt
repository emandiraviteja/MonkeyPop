package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.OfflineAttemptMetrics
import com.ravlal.monkeypop.data.local.OfflineAnalytics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineAttemptMetricsTest {
    @Test fun countsShotsAndAccuracyOnlyAfterAttemptStarts() {
        val metrics = OfflineAttemptMetrics()
        assertFalse(metrics.shotStarted())
        assertTrue(metrics.start())
        assertFalse(metrics.start())
        assertTrue(metrics.shotStarted())
        metrics.bubblePopped()
        metrics.bubblePopped()
        assertTrue(metrics.shotSettled())
        assertTrue(metrics.shotStarted())
        assertTrue(metrics.shotSettled())
        assertEquals(OfflineAttemptMetrics.Finished(true, 2, 1, 2), metrics.finish(true))
        assertNull(metrics.finish(false))
    }

    @Test fun terminalResultFlushesLastShotAndCannotCountTwice() {
        val metrics = OfflineAttemptMetrics()
        metrics.start()
        metrics.shotStarted()
        metrics.bubblePopped()
        assertEquals(OfflineAttemptMetrics.Finished(false, 1, 1, 1), metrics.finish(false))
        assertNull(metrics.finish(true))
        assertFalse(metrics.shotStarted())
    }

    @Test fun noShotPopIsNotAHitAndNoAttemptsDoNotFinish() {
        val metrics = OfflineAttemptMetrics()
        assertNull(metrics.finish(false))
        metrics.start()
        metrics.bubblePopped()
        assertEquals(OfflineAttemptMetrics.Finished(true, 0, 0, 1), metrics.finish(true))
    }

    @Test fun accuracyIsBoundedAndSafeForEmptyOrCorruptTotals() {
        assertEquals(0, OfflineAnalytics().accuracyPercent)
        assertEquals(50, OfflineAnalytics(shots = 4, successfulShots = 2).accuracyPercent)
        assertEquals(100, OfflineAnalytics(shots = 2, successfulShots = 5).accuracyPercent)
    }
}
