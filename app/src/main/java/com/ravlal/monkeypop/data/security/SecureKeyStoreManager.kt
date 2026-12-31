package com.ravlal.monkeypop.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import com.ravlal.monkeypop.data.local.UserProfileEntity

/**
 * Manages Android Keystore keys (API 24+) to:
 * 1. Encrypt/decrypt the random 32-byte SQLCipher database passphrase (AES-256-GCM).
 * 2. Compute/verify HMAC-SHA256 integrity hashes for the UserProfile row.
 */
object SecureKeyStoreManager {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val DB_KEY_ALIAS = "monkeypop_db_master_key"
    private const val HMAC_KEY_ALIAS = "monkeypop_profile_hmac_key"

    private const val META_PREFS = "monkeypop_keystore_meta"
    private const val KEY_WRAPPED_PASSPHRASE = "wrapped_passphrase"
    private const val KEY_WRAPPED_IV = "wrapped_iv"
    private const val GCM_TAG_BITS = 128
    private const val PASSPHRASE_BYTES = 32

    fun getOrCreateDatabasePassphrase(context: Context): ByteArray {
        val prefs = context.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE)
        val wrappedB64 = prefs.getString(KEY_WRAPPED_PASSPHRASE, null)
        val ivB64 = prefs.getString(KEY_WRAPPED_IV, null)

        if (wrappedB64 != null && ivB64 != null) {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateAesKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            return cipher.doFinal(Base64.decode(wrappedB64, Base64.NO_WRAP))
        }

        val passphrase = ByteArray(PASSPHRASE_BYTES).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateAesKey())
        val encrypted = cipher.doFinal(passphrase)

        prefs.edit()
            .putString(KEY_WRAPPED_PASSPHRASE, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString(KEY_WRAPPED_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .commit()

        return passphrase
    }

    /** Removes the wrapped DB passphrase only during an explicit destructive DB reset. */
    fun clearDatabasePassphrase(context: Context) {
        context.applicationContext.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_WRAPPED_PASSPHRASE)
            .remove(KEY_WRAPPED_IV)
            .commit()
    }

    fun computeIntegrityHash(profile: UserProfileEntity): String =
        computeHash(
            profile,
            includeWheelAdSpins = true,
            includeDailyMissions = true,
            includeWeeklyStarChest = true
        )

    private fun computeHash(
        profile: UserProfileEntity,
        includeWheelAdSpins: Boolean,
        includeDailyMissions: Boolean,
        includeWeeklyStarChest: Boolean
    ): String {
        val payload = buildString {
            append(profile.id).append('|')
            append(profile.coins).append('|')
            append(profile.colorBalls).append('|')
            append(profile.fireballs).append('|')
            append(profile.bombs).append('|')
            append(profile.lives).append('|')
            append(profile.livesEndTime).append('|')
            append(profile.wheelLastSpinTime).append('|')
            if (includeWheelAdSpins) {
                append(profile.wheelAdSpinsUsed).append('|')
                append(profile.wheelAdSpinsDay).append('|')
            }
            append(profile.dailyCycle).append('|')
            append(profile.dailyStartDay).append('|')
            append(profile.dailyClaimedMask).append('|')
            append(profile.dailyRecoveriesUsed).append('|')
            append(profile.dailyLastSeenDay).append('|')
            if (includeDailyMissions) {
                append(profile.missionActiveDay).append('|')
                append(profile.missionLastSeenDay).append('|')
                append(profile.missionProgressJson).append('|')
                append(profile.missionClaimedMask).append('|')
            }
            if (includeWeeklyStarChest) {
                append(profile.weeklyStarWeekKey).append('|')
                append(profile.weeklyStarsEarned).append('|')
                append(profile.weeklyChestClaimed).append('|')
                append(profile.weeklyStarLastSeenWeek).append('|')
            }
            append(profile.currentLevel).append('|')
            append(profile.levelStarsJson).append('|')
            append(profile.highScoresJson).append('|')
            append(profile.completedLevels).append('|')
            append(profile.totalStars).append('|')
            append(profile.totalScore).append('|')
            append(profile.seenTutorialsJson)
        }
        return try {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(getOrCreateHmacKey())
            val digest = mac.doFinal(payload.toByteArray(Charsets.UTF_8))
            Base64.encodeToString(digest, Base64.NO_WRAP)
        } catch (error: Exception) {
            android.util.Log.w("SecureKeyStoreManager", "HMAC integrity computation unavailable", error)
            ""
        }
    }

    enum class IntegrityStatus { VALID, LEGACY_VALID, MISMATCH, KEYSTORE_UNAVAILABLE, MISSING }

    fun checkIntegrity(profile: UserProfileEntity): IntegrityStatus {
        if (profile.integrityHash.isEmpty()) return IntegrityStatus.MISSING
        val expected = computeIntegrityHash(profile)
        if (expected.isEmpty()) return IntegrityStatus.KEYSTORE_UNAVAILABLE
        if (constantTimeEquals(expected, profile.integrityHash)) return IntegrityStatus.VALID
        val weeklyDefault = profile.weeklyStarWeekKey == 0L &&
            profile.weeklyStarsEarned == 0 &&
            !profile.weeklyChestClaimed &&
            profile.weeklyStarLastSeenWeek == 0L
        // Allow seamless one-time upgrade from schema v11 profiles without false tamper alerts.
        if (weeklyDefault) {
            val legacyV11 = computeHash(
                profile,
                includeWheelAdSpins = true,
                includeDailyMissions = true,
                includeWeeklyStarChest = false
            )
            if (legacyV11.isNotEmpty() && constantTimeEquals(legacyV11, profile.integrityHash)) {
                return IntegrityStatus.LEGACY_VALID
            }
        }
        val missionsDefault = profile.missionActiveDay == 0L &&
            profile.missionLastSeenDay == 0L &&
            profile.missionProgressJson == "{}" &&
            profile.missionClaimedMask == 0
        // Allow seamless one-time upgrade from schema v10 profiles without false tamper alerts.
        if (weeklyDefault && missionsDefault) {
            val legacyV10 = computeHash(
                profile,
                includeWheelAdSpins = true,
                includeDailyMissions = false,
                includeWeeklyStarChest = false
            )
            if (legacyV10.isNotEmpty() && constantTimeEquals(legacyV10, profile.integrityHash)) {
                return IntegrityStatus.LEGACY_VALID
            }
        }
        // Allow seamless one-time upgrade from schema v9 profiles without false tamper alerts.
        if (weeklyDefault && missionsDefault && profile.wheelAdSpinsUsed == 0 && profile.wheelAdSpinsDay == 0L) {
            val legacyV9 = computeHash(
                profile,
                includeWheelAdSpins = false,
                includeDailyMissions = false,
                includeWeeklyStarChest = false
            )
            if (legacyV9.isNotEmpty() && constantTimeEquals(legacyV9, profile.integrityHash)) {
                return IntegrityStatus.LEGACY_VALID
            }
        }
        return IntegrityStatus.MISMATCH
    }

    fun verifyIntegrityHash(profile: UserProfileEntity): Boolean =
        checkIntegrity(profile) == IntegrityStatus.VALID

    private fun getOrCreateAesKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (ks.getKey(DB_KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        keyGen.init(
            KeyGenParameterSpec.Builder(
                DB_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return keyGen.generateKey()
    }

    private fun getOrCreateHmacKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (ks.getKey(HMAC_KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, ANDROID_KEYSTORE)
        keyGen.init(
            KeyGenParameterSpec.Builder(
                HMAC_KEY_ALIAS,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
            ).build()
        )
        return keyGen.generateKey()
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var result = 0
        for (i in a.indices) {
            result = result or (a[i].code xor b[i].code)
        }
        return result == 0
    }
}
