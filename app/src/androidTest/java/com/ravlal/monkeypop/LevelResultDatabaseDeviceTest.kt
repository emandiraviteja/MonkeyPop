package com.ravlal.monkeypop

import android.content.Context
import androidx.room.Room
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.RoomDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ravlal.monkeypop.data.local.MonkeyPopDatabase
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.local.UserProfileDao
import com.ravlal.monkeypop.data.local.LevelProgress
import com.ravlal.monkeypop.data.local.EconomyTransaction
import com.ravlal.monkeypop.data.local.STATUS_COMMITTED
import com.ravlal.monkeypop.data.local.STATUS_PENDING
import com.ravlal.monkeypop.data.local.STATUS_REFUNDED
import com.ravlal.monkeypop.data.local.OfflineAnalytics
import com.ravlal.monkeypop.data.local.ActiveGameCheckpoint
import com.ravlal.monkeypop.data.repository.EconomyTransactionRoomWriter
import com.ravlal.monkeypop.data.repository.LevelResultRoomWriter
import com.ravlal.monkeypop.data.security.SecureKeyStoreManager
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.security.SecureRandom
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@Database(entities = [UserProfileEntity::class, LevelProgress::class], version = 2, exportSchema = false)
abstract class LegacyVersionTwoDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
}

@Entity(tableName = "economy_transactions")
data class LegacyEconomyTransactionV3(
    @PrimaryKey val transactionId: String,
    val operation: String,
    val item: String,
    val coinsDelta: Int,
    val itemDelta: Int,
    val coinsAfter: Int,
    val itemAfter: Int,
    val createdAt: Long
)

@Database(
    entities = [UserProfileEntity::class, LevelProgress::class, LegacyEconomyTransactionV3::class],
    version = 3,
    exportSchema = false
)
abstract class LegacyVersionThreeDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
}

/** Exercises encrypted Room persistence on-device without opening the player's real database. */
@RunWith(AndroidJUnit4::class)
class LevelResultDatabaseDeviceTest {
    @Test
    fun versionThreeMigrationPreservesReceiptsAndAddsCommittedStatus() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        System.loadLibrary("sqlcipher")
        val name = "economy-v3-migration-test-${System.currentTimeMillis()}.db"
        val passphrase = ByteArray(32).also(SecureRandom()::nextBytes)
        try {
            val legacy = Room.databaseBuilder(context, LegacyVersionThreeDatabase::class.java, name)
                .openHelperFactory(SupportOpenHelperFactory(passphrase)).build()
            val profile = UserProfileEntity(coins = 278)
            legacy.userProfileDao().upsertProfile(profile.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(profile)))
            legacy.openHelper.writableDatabase.execSQL("ALTER TABLE user_profile DROP COLUMN hapticsEnabled")
            listOf("dailyCycle", "dailyStartDay", "dailyClaimedMask", "dailyRecoveriesUsed", "dailyLastSeenDay",
                "reducedMotionEnabled", "colorAssistEnabled").forEach {
                legacy.openHelper.writableDatabase.execSQL("ALTER TABLE user_profile DROP COLUMN $it")
            }
            legacy.openHelper.writableDatabase.execSQL(
                "INSERT INTO economy_transactions VALUES ('legacy-v3', 'purchase', 'Color_ball', -50, 1, 278, 1, 1234)"
            )
            legacy.close()

            val upgraded = Room.databaseBuilder(context, MonkeyPopDatabase::class.java, name)
                .openHelperFactory(SupportOpenHelperFactory(passphrase))
                .addMigrations(
                    MonkeyPopDatabase.MIGRATION_3_4,
                    MonkeyPopDatabase.MIGRATION_4_5,
                    MonkeyPopDatabase.MIGRATION_5_6,
                    MonkeyPopDatabase.MIGRATION_6_7,
                    MonkeyPopDatabase.MIGRATION_7_8,
                    MonkeyPopDatabase.MIGRATION_8_9
                )
                .build()
            assertEquals(278, upgraded.userProfileDao().getProfile()!!.coins)
            assertTrue(upgraded.userProfileDao().getProfile()!!.hapticsEnabled)
            assertFalse(upgraded.userProfileDao().getProfile()!!.reducedMotionEnabled)
            assertFalse(upgraded.userProfileDao().getProfile()!!.colorAssistEnabled)
            assertEquals(STATUS_COMMITTED, upgraded.economyTransactionDao().get("legacy-v3")!!.status)
            assertTrue(upgraded.offlineAnalyticsDao().get() == null)
            upgraded.offlineAnalyticsDao().incrementStarted()
            upgraded.offlineAnalyticsDao().addFinished(1, 0, 2, 1, 4)
            assertEquals(OfflineAnalytics(attemptsStarted = 1, attemptsFinished = 1, wins = 1,
                shots = 2, successfulShots = 1, bubblesPopped = 4), upgraded.offlineAnalyticsDao().get())
            val checkpoint = ActiveGameCheckpoint(level = 62, formatVersion = 1,
                payload = "test-state", savedAtMillis = 12345L)
            upgraded.activeGameCheckpointDao().put(checkpoint)
            assertEquals(checkpoint, upgraded.activeGameCheckpointDao().get())
            upgraded.activeGameCheckpointDao().clear()
            assertTrue(upgraded.activeGameCheckpointDao().get() == null)
            upgraded.close()
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun versionTwoDatabaseMigratesWithoutLosingWalletOrProgress() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        System.loadLibrary("sqlcipher")
        val name = "economy-migration-device-test-${System.currentTimeMillis()}.db"
        val passphrase = ByteArray(32).also(SecureRandom()::nextBytes)
        try {
            val legacy = Room.databaseBuilder(context, LegacyVersionTwoDatabase::class.java, name)
                .openHelperFactory(SupportOpenHelperFactory(passphrase)).build()
            val saved = UserProfileEntity(coins = 321, colorBalls = 4)
            legacy.userProfileDao().upsertProfile(saved.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(saved)))
            legacy.openHelper.writableDatabase.execSQL("ALTER TABLE user_profile DROP COLUMN hapticsEnabled")
            listOf("dailyCycle", "dailyStartDay", "dailyClaimedMask", "dailyRecoveriesUsed", "dailyLastSeenDay",
                "reducedMotionEnabled", "colorAssistEnabled").forEach {
                legacy.openHelper.writableDatabase.execSQL("ALTER TABLE user_profile DROP COLUMN $it")
            }
            legacy.close()

            val upgraded = Room.databaseBuilder(context, MonkeyPopDatabase::class.java, name)
                .openHelperFactory(SupportOpenHelperFactory(passphrase))
                .addMigrations(
                    MonkeyPopDatabase.MIGRATION_2_3,
                    MonkeyPopDatabase.MIGRATION_3_4,
                    MonkeyPopDatabase.MIGRATION_4_5,
                    MonkeyPopDatabase.MIGRATION_5_6,
                    MonkeyPopDatabase.MIGRATION_6_7,
                    MonkeyPopDatabase.MIGRATION_7_8,
                    MonkeyPopDatabase.MIGRATION_8_9
                )
                .build()
            assertEquals(321, upgraded.userProfileDao().getProfile()!!.coins)
            assertEquals(4, upgraded.userProfileDao().getProfile()!!.colorBalls)
            assertTrue(upgraded.userProfileDao().getProfile()!!.hapticsEnabled)
            assertFalse(upgraded.userProfileDao().getProfile()!!.reducedMotionEnabled)
            assertFalse(upgraded.userProfileDao().getProfile()!!.colorAssistEnabled)
            assertTrue(upgraded.economyTransactionDao().recent(10).isEmpty())
            upgraded.close()
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun interruptedRecoveryPurchaseRefundsOnceAfterReopen() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        System.loadLibrary("sqlcipher")
        val name = "recovery-refund-device-test-${System.currentTimeMillis()}.db"
        val passphrase = ByteArray(32).also(SecureRandom()::nextBytes)
        try {
            var database = Room.databaseBuilder(context, MonkeyPopDatabase::class.java, name)
                .openHelperFactory(SupportOpenHelperFactory(passphrase)).build()
            val start = UserProfileEntity(coins = 100)
            database.userProfileDao().upsertProfile(start.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(start)))
            val charged = start.copy(coins = 50)
            val receipt = EconomyTransaction(
                "recovery:interrupted", "recovery-spend", "Coin", -50, -50, 50, 50,
                status = STATUS_PENDING
            )
            val writer = EconomyTransactionRoomWriter(database)
            assertEquals(EconomyTransactionRoomWriter.Status.APPLIED, writer.apply(charged, receipt).status)
            database.close()

            database = Room.databaseBuilder(context, MonkeyPopDatabase::class.java, name)
                .openHelperFactory(SupportOpenHelperFactory(passphrase)).build()
            val reopenedWriter = EconomyTransactionRoomWriter(database)
            assertEquals(100, reopenedWriter.refundInterruptedRecoveryPurchases()!!.coins)
            assertEquals(100, reopenedWriter.refundInterruptedRecoveryPurchases()!!.coins)
            assertEquals(STATUS_REFUNDED, database.economyTransactionDao().get("recovery:interrupted")!!.status)
            assertTrue(SecureKeyStoreManager.verifyIntegrityHash(database.userProfileDao().getProfile()!!))
            database.close()
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun usedRecoveryPurchaseSurvivesRestartWithoutRefund() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        System.loadLibrary("sqlcipher")
        val name = "recovery-settle-device-test-${System.currentTimeMillis()}.db"
        val passphrase = ByteArray(32).also(SecureRandom()::nextBytes)
        try {
            var database = Room.databaseBuilder(context, MonkeyPopDatabase::class.java, name)
                .openHelperFactory(SupportOpenHelperFactory(passphrase)).build()
            val start = UserProfileEntity(coins = 100)
            database.userProfileDao().upsertProfile(start.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(start)))
            val charged = start.copy(coins = 50)
            val receipt = EconomyTransaction(
                "recovery:used", "recovery-spend", "Coin", -50, -50, 50, 50,
                status = STATUS_PENDING
            )
            val writer = EconomyTransactionRoomWriter(database)
            assertEquals(EconomyTransactionRoomWriter.Status.APPLIED, writer.apply(charged, receipt).status)
            assertEquals(EconomyTransactionRoomWriter.Status.SETTLED, writer.settleRecoveryPurchase(receipt.transactionId).status)
            database.close()

            database = Room.databaseBuilder(context, MonkeyPopDatabase::class.java, name)
                .openHelperFactory(SupportOpenHelperFactory(passphrase)).build()
            assertEquals(50, EconomyTransactionRoomWriter(database).refundInterruptedRecoveryPurchases()!!.coins)
            assertEquals(STATUS_COMMITTED, database.economyTransactionDao().get(receipt.transactionId)!!.status)
            database.close()
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun economyReceiptAndBalanceAreAtomicDuplicateSafeAndNonNegative() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        System.loadLibrary("sqlcipher")
        val name = "economy-device-test-${System.currentTimeMillis()}.db"
        val passphrase = ByteArray(32).also(SecureRandom()::nextBytes)
        try {
            var database = Room.databaseBuilder(context, MonkeyPopDatabase::class.java, name)
                .openHelperFactory(SupportOpenHelperFactory(passphrase)).build()
            val profileDao = database.userProfileDao()
            val initial = UserProfileEntity(coins = 50)
            profileDao.upsertProfile(initial.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(initial)))
            val afterPurchase = initial.copy(coins = 0, colorBalls = 1)
            val receipt = EconomyTransaction("purchase:test-1", "purchase", "Color_ball", -50, 1, 0, 1)
            val writer = EconomyTransactionRoomWriter(database)
            assertEquals(EconomyTransactionRoomWriter.Status.APPLIED, writer.apply(afterPurchase, receipt).status)
            assertEquals(EconomyTransactionRoomWriter.Status.DUPLICATE, writer.apply(afterPurchase, receipt).status)
            val conflictingReuse = receipt.copy(itemDelta = 2, itemAfter = 2)
            assertEquals(EconomyTransactionRoomWriter.Status.CONFLICT, writer.apply(afterPurchase.copy(colorBalls = 2), conflictingReuse).status)
            assertEquals(0, profileDao.getProfile()!!.coins)
            assertEquals(1, profileDao.getProfile()!!.colorBalls)
            assertEquals(1, database.economyTransactionDao().recent(10).size)

            val invalid = EconomyTransaction("invalid", "spend", "Coin", -1, 0, -1, -1)
            assertEquals(EconomyTransactionRoomWriter.Status.INVALID, writer.apply(afterPurchase.copy(coins = -1), invalid).status)
            assertEquals(0, profileDao.getProfile()!!.coins)
            assertTrue(SecureKeyStoreManager.verifyIntegrityHash(profileDao.getProfile()!!))
            database.close()

            database = Room.databaseBuilder(context, MonkeyPopDatabase::class.java, name)
                .openHelperFactory(SupportOpenHelperFactory(passphrase)).build()
            assertEquals(0, database.userProfileDao().getProfile()!!.coins)
            assertEquals("purchase:test-1", database.economyTransactionDao().recent(10).single().transactionId)
            database.close()
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun concurrentDuplicateReceiptsApplyWalletChangeOnlyOnce() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        System.loadLibrary("sqlcipher")
        val name = "economy-concurrency-device-test-${System.currentTimeMillis()}.db"
        val passphrase = ByteArray(32).also(SecureRandom()::nextBytes)
        try {
            val database = Room.databaseBuilder(context, MonkeyPopDatabase::class.java, name)
                .openHelperFactory(SupportOpenHelperFactory(passphrase)).build()
            val initial = UserProfileEntity(coins = 100)
            database.userProfileDao().upsertProfile(initial.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(initial)))
            val after = initial.copy(coins = 50, colorBalls = 1)
            val receipt = EconomyTransaction("purchase:concurrent", "purchase", "Color_ball", -50, 1, 50, 1)
            val writer = EconomyTransactionRoomWriter(database)
            val pool = Executors.newFixedThreadPool(2)
            val start = CountDownLatch(1)
            val first = pool.submit<EconomyTransactionRoomWriter.Status> {
                start.await(); writer.apply(after, receipt).status
            }
            val second = pool.submit<EconomyTransactionRoomWriter.Status> {
                start.await(); writer.apply(after, receipt).status
            }
            start.countDown()
            val results = listOf(first.get(5, TimeUnit.SECONDS), second.get(5, TimeUnit.SECONDS))
            pool.shutdownNow()
            assertEquals(1, results.count { it == EconomyTransactionRoomWriter.Status.APPLIED })
            assertEquals(1, results.count { it == EconomyTransactionRoomWriter.Status.DUPLICATE })
            assertEquals(50, database.userProfileDao().getProfile()!!.coins)
            assertEquals(1, database.userProfileDao().getProfile()!!.colorBalls)
            assertEquals(1, database.economyTransactionDao().recent(10).size)
            database.close()
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun firstClearReplayAndReopenPersistAtomically() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        System.loadLibrary("sqlcipher")
        val name = "level-result-device-test-${System.currentTimeMillis()}.db"
        val passphrase = ByteArray(32).also(SecureRandom()::nextBytes)
        val factory = SupportOpenHelperFactory(passphrase)
        try {
            var database = Room.databaseBuilder(context, MonkeyPopDatabase::class.java, name)
                .openHelperFactory(factory)
                .build()
            val dao = database.userProfileDao()
            val initial = UserProfileEntity(coins = 50)
            val signedInitial = initial.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(initial))
            dao.upsertProfile(signedInitial)

            val first = LevelResultRoomWriter(database, dao).record(signedInitial, 1, 1, 100)
            assertTrue(first.firstClear)
            assertEquals(2, first.coinReward)
            assertEquals(52, dao.getProfile()!!.coins)
            assertEquals(2, dao.getProfile()!!.currentLevel)
            assertEquals(1, dao.getProfile()!!.completedLevels)
            assertEquals(1, database.levelProgressDao().get(1)!!.stars)

            database.close()
            database = Room.databaseBuilder(context, MonkeyPopDatabase::class.java, name)
                .openHelperFactory(SupportOpenHelperFactory(passphrase))
                .build()

            val reopenedDao = database.userProfileDao()
            val reopenedProfile = reopenedDao.getProfile()!!
            assertTrue(SecureKeyStoreManager.verifyIntegrityHash(reopenedProfile))
            assertEquals(52, reopenedProfile.coins)
            assertEquals(2, reopenedProfile.currentLevel)
            assertEquals(1, reopenedProfile.completedLevels)
            assertEquals(1, database.levelProgressDao().get(1)!!.stars)
            assertEquals(100, database.levelProgressDao().get(1)!!.score)

            val replay = LevelResultRoomWriter(database, reopenedDao).record(reopenedProfile, 1, 3, 250)
            assertFalse(replay.firstClear)
            assertEquals(0, replay.coinReward)
            val afterReplay = reopenedDao.getProfile()!!
            assertEquals(52, afterReplay.coins)
            assertEquals(1, afterReplay.completedLevels)
            assertEquals(3, database.levelProgressDao().get(1)!!.stars)
            assertEquals(250, database.levelProgressDao().get(1)!!.score)

            val duplicate = LevelResultRoomWriter(database, reopenedDao).record(afterReplay, 1, 2, 200)
            assertFalse(duplicate.firstClear)
            assertEquals(0, duplicate.coinReward)
            assertEquals(52, reopenedDao.getProfile()!!.coins)
            assertEquals(1, reopenedDao.getProfile()!!.completedLevels)
            assertEquals(3, database.levelProgressDao().get(1)!!.stars)
            assertEquals(250, database.levelProgressDao().get(1)!!.score)
            database.close()
        } finally {
            context.deleteDatabase(name)
        }
    }
}
