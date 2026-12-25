package com.ravlal.monkeypop

import com.ravlal.monkeypop.data.local.LevelProgress
import com.ravlal.monkeypop.data.local.PackedProgress
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.services.cloud.CloudProfileCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.ByteArrayOutputStream

@RunWith(AndroidJUnit4::class)
class CloudSaveCodecDeviceTest {
    @Test fun packedCloudProfileRoundTripsLongProgressAndPreferences() {
        val bytes = ByteArrayOutputStream()
        val entries = (1..12_000).map { LevelProgress(it, it % 4, it * 10) }
        PackedProgress.write(bytes) { after -> entries.asSequence().filter { it.level > after }.take(1000).toList() }
        val original = UserProfileEntity(
            playerName = "Monkey", profileNameSet = true, coins = 42_000,
            currentLevel = 12_001, levelStarsJson = PackedProgress.PREFIX +
                android.util.Base64.encodeToString(bytes.toByteArray(), android.util.Base64.NO_WRAP),
            highScoresJson = "{}", completedLevels = 12_000, totalStars = 18_000,
            totalScore = 900_000, hintEnabled = false, musicEnabled = false,
            soundEnabled = true, hapticsEnabled = false,
            reducedMotionEnabled = true, colorAssistEnabled = true
        )
        val decoded = CloudProfileCodec.decode(CloudProfileCodec.encode(original))
        assertEquals(original.currentLevel, decoded.currentLevel)
        assertEquals(original.coins, decoded.coins)
        assertEquals(original.levelStarsJson, decoded.levelStarsJson)
        assertEquals(original.completedLevels, decoded.completedLevels)
        assertFalse(decoded.hintEnabled)
        assertFalse(decoded.musicEnabled)
        assertFalse(decoded.hapticsEnabled)
        assertTrue(decoded.reducedMotionEnabled)
        assertTrue(decoded.colorAssistEnabled)
        assertEquals("", decoded.integrityHash)
    }

    @Test fun malformedAndFutureCloudVersionsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            CloudProfileCodec.decode("{\"version\":99}")
        }
        assertThrows(Exception::class.java) {
            CloudProfileCodec.decode("not-json")
        }
    }
}
