package com.ravlal.monkeypop.data.repository

import android.content.Context
import android.util.Log
import com.ravlal.monkeypop.shop.Item
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import com.ravlal.monkeypop.data.local.PackedProgress
import com.ravlal.monkeypop.data.local.LevelProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.ravlal.monkeypop.data.local.LegacyDataMigrator
import com.ravlal.monkeypop.data.local.MonkeyPopDatabase
import com.ravlal.monkeypop.data.local.OfflineAnalytics
import com.ravlal.monkeypop.data.local.ActiveGameCheckpoint
import com.ravlal.monkeypop.data.local.UserProfileDao
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.security.SecureKeyStoreManager
import com.ravlal.monkeypop.data.local.EconomyTransaction
import com.ravlal.monkeypop.data.local.STATUS_PENDING
import com.ravlal.monkeypop.services.cloud.CloudRestoreGuard
import com.ravlal.monkeypop.services.diagnostics.CrashReporter
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class LevelResultReceipt(
    val saved: Boolean,
    val coinReward: Int = 0,
    val firstClear: Boolean = false,
    val milestoneReached: Boolean = false
)

enum class RecoveryPurchaseOutcome { PURCHASED, INSUFFICIENT_COINS, RETRYABLE_FAILURE }

/**
 * Single source of truth for all player data backed by the encrypted Room `user_profile` table.
 *
 * Reads come from an in-memory synchronized snapshot (zero main-thread DB stalls), while writes
 * are signed with HMAC-SHA256 and serialized onto a dedicated single-thread IO executor.
 */
class UserProfileRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val ioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "MonkeyPop-SecureDB")
    }
    private val lock = Any()
    private val checkpointWriteGate = CheckpointWriteGate()
    private val economyWorkScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var db: MonkeyPopDatabase
    private lateinit var dao: UserProfileDao

    private val _profileFlow = MutableStateFlow(UserProfileEntity())
    val profileFlow: StateFlow<UserProfileEntity> = _profileFlow.asStateFlow()

    @Volatile
    var wasTampered: Boolean = false
        private set

    @Volatile
    var recoveredFromDatabaseFailure: Boolean = false
        private set

    @Volatile
    var storageUnavailable: Boolean = false
        private set

    private val _lastWriteFailed = MutableStateFlow(false)
    val lastWriteFailed: StateFlow<Boolean> = _lastWriteFailed.asStateFlow()

    private val reportedErrorTags = ConcurrentHashMap.newKeySet<String>()
    private val pendingProfileRetry = AtomicReference<UserProfileEntity?>(null)
    private val pendingEconomyRetries = ConcurrentLinkedQueue<Pair<UserProfileEntity, EconomyTransaction>>()
    private val pendingLevelResults = ConcurrentLinkedQueue<PendingLevelResult>()

    private data class PendingLevelResult(val level: Int, val stars: Int, val score: Int)

    private fun reportStorageError(tag: String, error: Throwable) {
        if (reportedErrorTags.add(tag)) {
            CrashReporter.recordNonFatal(tag, error)
        }
    }

    private fun reportStorageMessage(tag: String, message: String) {
        if (reportedErrorTags.add(tag)) {
            CrashReporter.recordNonFatalMessage(tag, message)
        }
    }

    private fun isStorageReady(): Boolean = ::db.isInitialized && ::dao.isInitialized

    private suspend fun <T> runOnDbExecutor(block: () -> T): T = suspendCancellableCoroutine { cont ->
        val future = try {
            ioExecutor.submit {
                if (cont.isCancelled) return@submit
                try {
                    val result = block()
                    if (cont.isActive) cont.resume(result)
                } catch (error: Throwable) {
                    if (cont.isActive) cont.resumeWithException(error)
                }
            }
        } catch (error: Throwable) {
            if (cont.isActive) cont.resumeWithException(error)
            return@suspendCancellableCoroutine
        }
        cont.invokeOnCancellation { future.cancel(false) }
    }

    /** Queues a failed level win for background retry so leaving to the map never drops progress. */
    fun enqueuePendingLevelResult(level: Int, stars: Int, score: Int) {
        if (level !in 1..UserProfileEntity.TOTAL_LEVELS) return
        pendingLevelResults.offer(PendingLevelResult(level, stars, score))
        retryPendingWritesAsync()
    }

    private fun retryPendingWritesAsync() {
        if (!isStorageReady()) return
        val hasWork = pendingProfileRetry.get() != null ||
            pendingEconomyRetries.isNotEmpty() ||
            pendingLevelResults.isNotEmpty()
        if (!hasWork) return
        ioExecutor.execute { drainPendingRetriesOnExecutor() }
    }

    private fun drainPendingRetriesOnExecutor(includeLevelResults: Boolean = true) {
        if (!isStorageReady()) return
        try {
            pendingProfileRetry.getAndSet(null)?.let { retryProfile ->
                try {
                    dao.upsertProfile(
                        retryProfile.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(retryProfile))
                    )
                    _lastWriteFailed.value = false
                } catch (error: Exception) {
                    pendingProfileRetry.compareAndSet(null, retryProfile)
                    _lastWriteFailed.value = true
                    reportStorageError("profile_retry_failed", error)
                }
            }
            var econAttempt = 0
            val econLimit = pendingEconomyRetries.size
            while (econAttempt < econLimit) {
                val item = pendingEconomyRetries.poll() ?: break
                econAttempt++
                try {
                    EconomyTransactionRoomWriter(db).apply(item.first, item.second)
                } catch (error: Exception) {
                    pendingEconomyRetries.offer(item)
                    _lastWriteFailed.value = true
                    reportStorageError("economy_retry_failed", error)
                    break
                }
            }
            if (includeLevelResults) {
                drainPendingLevelResultsOnExecutor()
            }
        } catch (error: Exception) {
            reportStorageError("drain_pending_retries_failed", error)
        }
    }

    private fun drainPendingLevelResultsOnExecutor() {
        var lvlAttempt = 0
        val lvlLimit = pendingLevelResults.size
        while (lvlAttempt < lvlLimit) {
            val pending = pendingLevelResults.poll() ?: break
            lvlAttempt++
            try {
                val current = synchronized(lock) { snapshot }
                val update = LevelResultRoomWriter(db, dao).record(
                    current, pending.level, pending.stars, pending.score
                )
                val signed = dao.getProfile() ?: update.profile
                val mergedForDisk: UserProfileEntity? = synchronized(lock) {
                    if (_profileFlow.value === current) {
                        _profileFlow.value = signed
                        null
                    } else {
                        val latest = _profileFlow.value
                        val coinDelta = update.profile.coins - current.coins
                        val completedDelta = update.profile.completedLevels - current.completedLevels
                        val starsDelta = update.profile.totalStars - current.totalStars
                        val scoreDelta = update.profile.totalScore - current.totalScore
                        val merged = latest.copy(
                            updatedAt = System.currentTimeMillis(),
                            coins = (latest.coins.toLong() + coinDelta)
                                .coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
                            currentLevel = maxOf(latest.currentLevel, update.profile.currentLevel),
                            completedLevels = (latest.completedLevels.toLong() + completedDelta)
                                .coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
                            totalStars = (latest.totalStars.toLong() + starsDelta)
                                .coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
                            totalScore = (latest.totalScore + scoreDelta).coerceAtLeast(0L)
                        )
                        _profileFlow.value = merged
                        merged
                    }
                }
                if (mergedForDisk != null) {
                    dao.upsertProfile(
                        mergedForDisk.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(mergedForDisk))
                    )
                }
            } catch (error: Exception) {
                pendingLevelResults.offer(pending)
                _lastWriteFailed.value = true
                reportStorageError("level_result_retry_failed", error)
                break
            }
        }
    }

    val snapshot: UserProfileEntity
        get() = _profileFlow.value

    /** Enqueue on the repository-owned worker so Activity recreation cannot cancel the write. */
    fun recordOfflineAttemptStarted() {
        if (!isStorageReady()) return
        ioExecutor.submit {
            try { db.offlineAnalyticsDao().incrementStarted() }
            catch (error: Exception) { Log.e(TAG, "Unable to save local attempt counter", error) }
        }
    }

    /** One atomic aggregate write per completed attempt; never sent to a service. */
    fun recordOfflineAttemptFinished(
        won: Boolean,
        shots: Long,
        successfulShots: Long,
        bubblesPopped: Long
    ) {
        if (!isStorageReady()) return
        val safeShots = shots.coerceAtLeast(0)
        ioExecutor.submit {
            try {
                db.offlineAnalyticsDao().addFinished(
                    wins = if (won) 1 else 0,
                    losses = if (won) 0 else 1,
                    shots = safeShots,
                    successfulShots = successfulShots.coerceIn(0, safeShots),
                    bubblesPopped = bubblesPopped.coerceAtLeast(0)
                )
            } catch (error: Exception) {
                Log.e(TAG, "Unable to save local attempt result", error)
            }
        }
    }

    suspend fun getOfflineAnalytics(): OfflineAnalytics? = withContext(Dispatchers.IO) {
        if (!isStorageReady()) return@withContext null
        runCatching { runOnDbExecutor { db.offlineAnalyticsDao().get() } }
            .onFailure { Log.e(TAG, "Unable to read offline analytics", it) }
            .getOrNull()
    }

    fun invalidateActiveGameCheckpoint(): Long = checkpointWriteGate.invalidate()

    /** Invalidate stale writers and enqueue the clear before another attempt can read the row. */
    fun invalidateAndQueueCheckpointClear(): Long = checkpointWriteGate.invalidateAndRun {
        if (!isStorageReady()) return@invalidateAndRun
        ioExecutor.execute {
            try { db.activeGameCheckpointDao().clear() }
            catch (error: Exception) { Log.e(TAG, "Unable to clear active-game checkpoint", error) }
        }
    }

    suspend fun saveActiveGameCheckpoint(level: Int, payload: String, token: Long): Boolean {
        if (!isStorageReady()) return false
        if (level !in 1..UserProfileEntity.TOTAL_LEVELS || payload.isBlank() || payload.length > 256_000) {
            return false
        }
        return try {
            runOnDbExecutor {
                checkpointWriteGate.runIfCurrent(token) {
                    db.activeGameCheckpointDao().put(
                        ActiveGameCheckpoint(
                            level = level,
                            formatVersion = ActiveGameCheckpoint.CURRENT_FORMAT,
                            payload = payload,
                            savedAtMillis = System.currentTimeMillis()
                        )
                    )
                }
            }
        } catch (error: Exception) {
            Log.e(TAG, "Unable to persist active-game checkpoint", error)
            false
        }
    }

    suspend fun getActiveGameCheckpoint(): ActiveGameCheckpoint? {
        if (!isStorageReady()) return null
        return try {
            runOnDbExecutor { db.activeGameCheckpointDao().get() }
                ?.takeIf {
                    it.formatVersion == ActiveGameCheckpoint.CURRENT_FORMAT &&
                        it.level in 1..UserProfileEntity.TOTAL_LEVELS &&
                        it.payload.length <= 256_000
                }
        } catch (error: Exception) {
            Log.e(TAG, "Unable to read active-game checkpoint", error)
            null
        }
    }

    suspend fun clearActiveGameCheckpoint() = withContext(Dispatchers.IO) {
        if (isStorageReady()) invalidateAndQueueCheckpointClear()
    }

    val currentLevel: Int
        get() = snapshot.currentLevel.coerceIn(
            UserProfileEntity.STARTING_LEVEL,
            UserProfileEntity.TOTAL_LEVELS
        )

    val isProfileNameSet: Boolean
        get() = snapshot.profileNameSet

    init {
        val initial = try {
            db = MonkeyPopDatabase.getInstance(appContext)
            dao = db.userProfileDao()
            // Blocking initial load on the IO thread ensures migration finishes cleanly before first frame.
            val loaded: Future<UserProfileEntity> = ioExecutor.submit<UserProfileEntity> {
                val profile = loadOrMigrateProfile()
                EconomyTransactionRoomWriter(db).refundInterruptedRecoveryPurchases() ?: profile
            }
            loaded.get()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open encrypted database; recovering with a default profile", e)
            reportStorageError("db_open_failed", e)
            recoveredFromDatabaseFailure = true
            val profile = UserProfileEntity()
            val fallback = profile.copy(
                integrityHash = SecureKeyStoreManager.computeIntegrityHash(profile)
            )
            try {
                MonkeyPopDatabase.resetAfterOpenFailure(appContext)
                db = MonkeyPopDatabase.getInstance(appContext)
                dao = db.userProfileDao()
                ioExecutor.submit { dao.upsertProfile(fallback) }.get()
            } catch (persistError: Exception) {
                storageUnavailable = true
                Log.e(TAG, "Failed to recreate encrypted profile storage", persistError)
                reportStorageError("db_recreate_failed", persistError)
            }
            fallback
        }
        _profileFlow.value = initial
    }

    private fun loadOrMigrateProfile(): UserProfileEntity {
        val existing = dao.getProfile()
        if (existing != null) {
            val integrityStatus = SecureKeyStoreManager.checkIntegrity(existing)
            when (integrityStatus) {
                SecureKeyStoreManager.IntegrityStatus.MISMATCH -> {
                    wasTampered = true
                    Log.w(TAG, "UserProfile integrity hash mismatch detected!")
                    reportStorageMessage("profile_integrity_mismatch", "UserProfile HMAC mismatch detected")
                }
                SecureKeyStoreManager.IntegrityStatus.KEYSTORE_UNAVAILABLE -> {
                    Log.w(TAG, "Android Keystore unavailable during integrity check; skipping tamper flag")
                    reportStorageMessage("keystore_integrity_unavailable", "Keystore HMAC unavailable on load")
                }
                SecureKeyStoreManager.IntegrityStatus.LEGACY_VALID -> {
                    Log.i(TAG, "UserProfile upgraded from legacy hash (v9–v11); re-signing")
                }
                SecureKeyStoreManager.IntegrityStatus.MISSING -> {
                    Log.w(TAG, "UserProfile integrity hash missing; re-signing")
                }
                SecureKeyStoreManager.IntegrityStatus.VALID -> Unit
            }
            val clearedMax = db.levelProgressDao().maxLevel() ?: 0
            // Automatically unlock the next level when new JSON levels are added past a previous cap.
            val advanced = if (clearedMax >= existing.currentLevel && clearedMax < UserProfileEntity.TOTAL_LEVELS) {
                existing.copy(currentLevel = clearedMax + 1)
            } else existing
            val safe = sanitizeLoadedProfile(advanced)
            val shouldResign = safe != existing ||
                integrityStatus == SecureKeyStoreManager.IntegrityStatus.LEGACY_VALID ||
                integrityStatus == SecureKeyStoreManager.IntegrityStatus.MISMATCH ||
                integrityStatus == SecureKeyStoreManager.IntegrityStatus.MISSING
            if (shouldResign) {
                val normalizedFields = safe.copy(updatedAt = System.currentTimeMillis())
                val normalized = normalizedFields.copy(
                    integrityHash = SecureKeyStoreManager.computeIntegrityHash(normalizedFields)
                )
                dao.upsertProfile(normalized)
                return normalized
            }
            return safe
        }
        val fresh = UserProfileEntity().let {
            it.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(it))
        }
        dao.upsertProfile(fresh)
        return fresh
    }

    /** Clamp persisted values before they reach timers, progress UI, or economy operations. */
    private fun sanitizeLoadedProfile(profile: UserProfileEntity): UserProfileEntity {
        val safeName = profile.playerName.filter { it.isLetter() }
            .take(UserProfileEntity.MAX_PLAYER_NAME_LENGTH)
        val profileNameSet = profile.profileNameSet && safeName.isNotEmpty()
        val safeLives = profile.lives.coerceIn(0, UserProfileEntity.MAX_LIVES)
        // A previous final level stays selected until more levels are added.
        val next = profile.currentLevel.coerceIn(UserProfileEntity.STARTING_LEVEL, UserProfileEntity.TOTAL_LEVELS)
        return profile.copy(
            playerName = safeName.ifEmpty { UserProfileEntity.DEFAULT_PLAYER_NAME },
            profileNameSet = profileNameSet,
            schemaVersion = UserProfileEntity.CURRENT_SCHEMA_VERSION,
            coins = profile.coins.coerceAtLeast(0),
            colorBalls = profile.colorBalls.coerceAtLeast(0),
            fireballs = profile.fireballs.coerceAtLeast(0),
            bombs = profile.bombs.coerceAtLeast(0),
            lives = safeLives,
            livesMillisLeft = profile.livesMillisLeft.coerceIn(0L, UserProfileEntity.LIVES_RECHARGE_INTERVAL_MS),
            livesEndTime = profile.livesEndTime.coerceAtLeast(0L),
            wheelLastSpinTime = profile.wheelLastSpinTime.coerceAtLeast(0L),
            wheelAdSpinsUsed = profile.wheelAdSpinsUsed.coerceIn(0, UserProfileEntity.WHEEL_MAX_AD_SPINS_PER_DAY),
            wheelAdSpinsDay = profile.wheelAdSpinsDay.coerceAtLeast(0L),
            dailyCycle = profile.dailyCycle.coerceAtLeast(1),
            dailyStartDay = profile.dailyStartDay.coerceAtLeast(0L),
            dailyClaimedMask = profile.dailyClaimedMask and DailyLoginPolicy.FULL_MASK,
            dailyRecoveriesUsed = profile.dailyRecoveriesUsed.coerceIn(0, DailyLoginPolicy.MAX_RECOVERIES_PER_CYCLE),
            dailyLastSeenDay = profile.dailyLastSeenDay.coerceAtLeast(0L),
            missionActiveDay = profile.missionActiveDay.coerceAtLeast(0L),
            missionLastSeenDay = profile.missionLastSeenDay.coerceAtLeast(0L),
            missionProgressJson = profile.missionProgressJson.ifBlank { "{}" },
            missionClaimedMask = profile.missionClaimedMask and UserProfileEntity.MISSION_FULL_MASK,
            weeklyStarWeekKey = profile.weeklyStarWeekKey.coerceAtLeast(0L),
            weeklyStarsEarned = profile.weeklyStarsEarned.coerceIn(0, 780),
            weeklyStarLastSeenWeek = profile.weeklyStarLastSeenWeek.coerceAtLeast(0L),
            currentLevel = next,
            completedLevels = profile.completedLevels.coerceAtLeast(0),
            totalStars = profile.totalStars.coerceAtLeast(0),
            totalScore = profile.totalScore.coerceAtLeast(0L)
        )
    }

    private fun update(transform: (UserProfileEntity) -> UserProfileEntity): UserProfileEntity {
        val signed: UserProfileEntity
        synchronized(lock) {
            val updated = transform(_profileFlow.value).copy(updatedAt = System.currentTimeMillis())
            signed = updated.copy(integrityHash = "")
            _profileFlow.value = signed
            // Enqueue while holding the same lock that assigns the snapshot. Otherwise two
            // callers can publish snapshots in order A,B but enqueue persistence as B,A,
            // leaving an older profile on disk after process death.
            ioExecutor.execute {
                try {
                    if (::dao.isInitialized) {
                        drainPendingRetriesOnExecutor(includeLevelResults = false)
                        dao.upsertProfile(
                            signed.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(signed))
                        )
                        pendingProfileRetry.compareAndSet(signed, null)
                        _lastWriteFailed.value = false
                        drainPendingLevelResultsOnExecutor()
                    } else {
                        pendingProfileRetry.set(signed)
                        _lastWriteFailed.value = true
                        Log.e(TAG, "Profile storage is unavailable; queued update for retry")
                        reportStorageMessage("profile_storage_unavailable", "dao uninitialized on profile update")
                    }
                } catch (e: Exception) {
                    pendingProfileRetry.set(signed)
                    _lastWriteFailed.value = true
                    Log.e(TAG, "Failed to persist encrypted user profile", e)
                    reportStorageError("profile_write_failed", e)
                }
            }
        }
        return signed
    }

    /** Replace local progress and profile atomically. Called from the cloud IO dispatcher. */
    fun restoreCloudProfileDurably(expected: UserProfileEntity, restored: UserProfileEntity): Boolean {
        synchronized(lock) {
            if (!isStorageReady()) {
                reportStorageMessage("cloud_restore_storage_unavailable", "storage unavailable during restore")
                return false
            }
            if (!CloudRestoreGuard.hasSameRestoreState(expected, snapshot)) {
                reportStorageMessage(
                    "cloud_restore_stale_local",
                    "expectedLvl=${expected.currentLevel},curLvl=${snapshot.currentLevel}," +
                        "expectedCoins=${expected.coins},curCoins=${snapshot.coins}"
                )
                return false
            }
            return try {
                val signed = ioExecutor.submit<UserProfileEntity> {
                    var count = 0
                    val normalized = sanitizeLoadedProfile(restored.copy(
                        levelStarsJson = "{}", highScoresJson = "{}"
                    ))
                    db.runInTransaction {
                        val progress = db.levelProgressDao()
                        progress.clear()
                        if (restored.levelStarsJson.startsWith(PackedProgress.PREFIX)) {
                            val bytes = android.util.Base64.decode(
                                restored.levelStarsJson.removePrefix(PackedProgress.PREFIX), android.util.Base64.NO_WRAP)
                            count = PackedProgress.read(bytes.inputStream()) { progress.putAll(it) }
                        } else {
                            val stars = JSONObject(restored.levelStarsJson)
                            val scores = JSONObject(restored.highScoresJson)
                            val batch = ArrayList<LevelProgress>(1000)
                            for (key in stars.keys()) {
                                val level = key.toIntOrNull() ?: continue
                                if (level !in 1..UserProfileEntity.TOTAL_LEVELS) continue
                                batch.add(LevelProgress(level, stars.optInt(key).coerceIn(0, 3), scores.optInt(key).coerceAtLeast(0)))
                                count++
                                if (batch.size == 1000) { progress.putAll(batch); batch.clear() }
                            }
                            if (batch.isNotEmpty()) progress.putAll(batch)
                        }
                        val complete = normalized.copy(completedLevels = count)
                        val signedComplete = complete.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(complete))
                        dao.upsertProfile(signedComplete)
                        val coinDelta = complete.coins.toLong() - snapshot.coins.toLong()
                        db.economyTransactionDao().insertIfAbsent(
                            EconomyTransaction(
                                transactionId = "cloud-restore:${UUID.randomUUID()}",
                                operation = "cloud-restore",
                                item = Item.COIN,
                                coinsDelta = coinDelta.coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt(),
                                itemDelta = coinDelta.coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt(),
                                coinsAfter = complete.coins,
                                itemAfter = complete.coins
                            )
                        )
                    }
                    normalized.copy(completedLevels = count).let {
                        it.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(it))
                    }
                }.get()
                _profileFlow.value = signed
                true
            } catch (error: Exception) {
                Log.e(TAG, "Failed to restore profile", error)
                reportStorageError("cloud_restore_failed", error)
                false
            }
        }
    }

    /** Wait briefly for writes already queued by the UI/game thread to finish. */
    fun flushPendingWrites(timeoutMillis: Long = 2_000L): Boolean {
        return try {
            ioExecutor.submit { drainPendingRetriesOnExecutor() }.get(timeoutMillis, TimeUnit.MILLISECONDS)
            true
        } catch (e: Exception) {
            _lastWriteFailed.value = true
            Log.w(TAG, "Timed out waiting for profile writes to finish", e)
            reportStorageError("profile_flush_timeout", e)
            false
        }
    }

    // -------------------------------------------------------------------------
    // Economy / Items (coins & boosters)
    // -------------------------------------------------------------------------
    fun getItemNum(name: String): Int {
        val p = snapshot
        return when (name) {
            Item.COIN -> p.coins
            Item.COLOR_BALL -> p.colorBalls
            Item.FIREBALL -> p.fireballs
            Item.BOMB -> p.bombs
            else -> 0
        }
    }

    fun updateItemNum(name: String, num: Int) {
        if (name !in setOf(Item.COIN, Item.COLOR_BALL, Item.FIREBALL, Item.BOMB)) return
        val safe = num.coerceAtLeast(0)
        updateEconomy(name, "set", UUID.randomUUID().toString()) { p ->
            when (name) {
                Item.COIN -> p.copy(coins = safe)
                Item.COLOR_BALL -> p.copy(colorBalls = safe)
                Item.FIREBALL -> p.copy(fireballs = safe)
                Item.BOMB -> p.copy(bombs = safe)
                else -> p
            }
        }
    }

    fun addItem(name: String, delta: Int) {
        if (name !in setOf(Item.COIN, Item.COLOR_BALL, Item.FIREBALL, Item.BOMB)) return
        updateEconomy(name, if (delta >= 0) "grant" else "consume", UUID.randomUUID().toString()) {
            EconomyPolicy.add(it, name, delta)
        }
    }

    fun spendCoins(amount: Int): Boolean {
        if (amount < 0) return false
        synchronized(lock) {
            val next = EconomyPolicy.spend(_profileFlow.value, amount) ?: return false
            updateEconomy(Item.COIN, "spend", UUID.randomUUID().toString()) { next }
            return true
        }
    }

    /** Atomically charges a shop price and grants one item in the same profile write. */
    fun purchaseItem(name: String, price: Int): Boolean {
        synchronized(lock) {
            val next = EconomyPolicy.purchase(_profileFlow.value, name, price) ?: return false
            updateEconomy(name, "purchase", UUID.randomUUID().toString()) { next }
            return true
        }
    }

    /** Apply a shop purchase (single or bulk) only after the wallet and receipt are committed to Room. */
    suspend fun purchaseItemDurably(
        name: String,
        price: Int,
        transactionId: String,
        quantity: Int = 1
    ): Boolean =
        commitItemTransaction(name, "purchase", transactionId, duplicateMatches = {
            it.status == com.ravlal.monkeypop.data.local.STATUS_COMMITTED &&
                it.coinsDelta == -price && it.itemDelta == quantity
        }) { profile ->
            EconomyPolicy.purchase(profile, name, price, quantity)
        }

    /** Persist ad, wheel, or booster grants before the UI reports them as received. */
    suspend fun addItemDurably(
        name: String,
        delta: Int,
        transactionId: String,
        operation: String = if (delta >= 0) "grant" else "consume",
        wheelTimeMillis: Long? = null
    ): Boolean = commitItemTransaction(
        name,
        operation,
        transactionId,
        duplicateMatches = { receipt ->
            receipt.status == com.ravlal.monkeypop.data.local.STATUS_COMMITTED &&
                receipt.itemDelta == delta &&
                receipt.coinsDelta == if (name == Item.COIN) delta else 0
        }
    ) { profile ->
        if (name !in setOf(Item.COIN, Item.COLOR_BALL, Item.FIREBALL, Item.BOMB)) return@commitItemTransaction null
        EconomyPolicy.add(profile, name, delta).let { updated ->
            if (wheelTimeMillis == null) updated
            else updated.copy(wheelLastSpinTime = wheelTimeMillis.coerceAtLeast(0L))
        }
    }

    /** Runs verified reward persistence independently of Activity recreation. */
    fun enqueueDurableItemTransaction(
        name: String,
        delta: Int,
        transactionId: String,
        operation: String,
        wheelTimeMillis: Long? = null,
        onComplete: (Boolean) -> Unit = {}
    ) {
        economyWorkScope.launch {
            var committed = false
            repeat(3) { attempt ->
                if (!committed) {
                    committed = addItemDurably(name, delta, transactionId, operation, wheelTimeMillis)
                    if (!committed && attempt < 2) delay(250L * (attempt + 1))
                }
            }
            withContext(Dispatchers.Main.immediate) { onComplete(committed) }
        }
    }

    /** Persist coin recovery before granting extra moves or time in the active attempt. */
    suspend fun beginRecoveryPurchase(amount: Int, transactionId: String): RecoveryPurchaseOutcome =
        withContext(Dispatchers.IO) {
            if (!isStorageReady() || amount <= 0 || transactionId.isBlank()) {
                return@withContext RecoveryPurchaseOutcome.RETRYABLE_FAILURE
            }
            synchronized(lock) {
                try {
                    val existing = ioExecutor.submit<Pair<EconomyTransaction?, UserProfileEntity?>> {
                        db.economyTransactionDao().get(transactionId) to dao.getProfile()
                    }.get()
                    existing.first?.let { prior ->
                        val samePendingPurchase = prior.operation == "recovery-spend" && prior.item == Item.COIN &&
                            prior.status == STATUS_PENDING && prior.coinsDelta == -amount && prior.itemDelta == -amount
                        if (samePendingPurchase) existing.second?.let { _profileFlow.value = it }
                        return@synchronized if (samePendingPurchase) RecoveryPurchaseOutcome.PURCHASED
                        else RecoveryPurchaseOutcome.RETRYABLE_FAILURE
                    }
                    val before = snapshot
                    val after = EconomyPolicy.spend(before, amount)
                        ?: return@synchronized RecoveryPurchaseOutcome.INSUFFICIENT_COINS
                    val receipt = EconomyTransaction(
                        transactionId = transactionId,
                        operation = "recovery-spend",
                        item = Item.COIN,
                        coinsDelta = after.coins - before.coins,
                        itemDelta = after.coins - before.coins,
                        coinsAfter = after.coins,
                        itemAfter = after.coins,
                        status = STATUS_PENDING
                    )
                    val result = ioExecutor.submit<EconomyTransactionRoomWriter.Result> {
                        EconomyTransactionRoomWriter(db).apply(after, receipt)
                    }.get()
                    if (result.status == EconomyTransactionRoomWriter.Status.APPLIED ||
                        result.status == EconomyTransactionRoomWriter.Status.DUPLICATE) {
                        result.persistedProfile?.let { _profileFlow.value = it }
                        RecoveryPurchaseOutcome.PURCHASED
                    } else RecoveryPurchaseOutcome.RETRYABLE_FAILURE
                } catch (error: Exception) {
                    Log.e(TAG, "Unable to commit recovery purchase", error)
                    reportStorageError("recovery_purchase_commit_failed", error)
                    try {
                        ioExecutor.submit<UserProfileEntity?> { dao.getProfile() }.get()?.let { _profileFlow.value = it }
                    } catch (refreshError: Exception) {
                        Log.e(TAG, "Unable to refresh profile after recovery transaction", refreshError)
                    }
                    RecoveryPurchaseOutcome.RETRYABLE_FAILURE
                }
            }
        }

    /** Keep the recovery receipt refundable until the player actually uses the granted shot/time. */
    suspend fun settleRecoveryPurchase(transactionId: String): Boolean = withContext(Dispatchers.IO) {
        if (!isStorageReady() || transactionId.isBlank()) return@withContext false
        synchronized(lock) {
            try {
                val result = ioExecutor.submit<EconomyTransactionRoomWriter.Result> {
                    EconomyTransactionRoomWriter(db).settleRecoveryPurchase(transactionId)
                }.get()
                result.status == EconomyTransactionRoomWriter.Status.SETTLED
            } catch (error: Exception) {
                Log.e(TAG, "Unable to settle recovery purchase", error)
                reportStorageError("recovery_purchase_settle_failed", error)
                false
            }
        }
    }

    /** Refunds unconsumed recovery offers after a new activity/process starts. */
    suspend fun recoverInterruptedRecoveryPurchases() = withContext(Dispatchers.IO) {
        if (!isStorageReady()) return@withContext
        synchronized(lock) {
            try {
                val profile = ioExecutor.submit<UserProfileEntity?> {
                    EconomyTransactionRoomWriter(db).refundInterruptedRecoveryPurchases()
                }.get()
                profile?.let { _profileFlow.value = it }
            } catch (error: Exception) {
                Log.e(TAG, "Unable to recover interrupted coin offer", error)
                reportStorageError("recovery_purchase_refund_failed", error)
            }
        }
    }

    private suspend fun commitItemTransaction(
        item: String,
        operation: String,
        transactionId: String,
        receiptStatus: String = com.ravlal.monkeypop.data.local.STATUS_COMMITTED,
        duplicateMatches: (EconomyTransaction) -> Boolean = { it.status == receiptStatus },
        transform: (UserProfileEntity) -> UserProfileEntity?
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isStorageReady() || transactionId.isBlank()) return@withContext false
        synchronized(lock) {
            try {
                val existing = ioExecutor.submit<Pair<EconomyTransaction?, UserProfileEntity?>> {
                    db.economyTransactionDao().get(transactionId) to dao.getProfile()
                }.get()
                val prior = existing.first
                if (prior != null) {
                    val sameIntent = prior.operation == operation && prior.item == item && duplicateMatches(prior)
                    if (sameIntent) existing.second?.let { _profileFlow.value = it }
                    return@synchronized sameIntent
                }
            } catch (error: Exception) {
                Log.e(TAG, "Unable to check economy transaction receipt", error)
                reportStorageError("economy_receipt_check_failed", error)
                return@synchronized false
            }
            val before = snapshot
            val after = transform(before) ?: return@synchronized false
            val receipt = EconomyTransaction(
                transactionId = transactionId,
                operation = operation,
                item = item,
                coinsDelta = after.coins - before.coins,
                itemDelta = itemCount(after, item) - itemCount(before, item),
                coinsAfter = after.coins,
                itemAfter = itemCount(after, item),
                status = receiptStatus
            )
            try {
                val result = ioExecutor.submit<EconomyTransactionRoomWriter.Result> {
                    EconomyTransactionRoomWriter(db).apply(after, receipt)
                }.get()
                if (result.status == EconomyTransactionRoomWriter.Status.APPLIED ||
                    result.status == EconomyTransactionRoomWriter.Status.DUPLICATE) {
                    result.persistedProfile?.let { _profileFlow.value = it }
                    true
                } else false
            } catch (error: Exception) {
                Log.e(TAG, "Durable economy transaction failed", error)
                reportStorageError("economy_durable_tx_failed", error)
                false
            }
        }
    }

    /** Publish optimistically, then persist wallet and receipt atomically on the serial DB queue. */
    private fun updateEconomy(
        item: String,
        operation: String,
        transactionId: String,
        transform: (UserProfileEntity) -> UserProfileEntity
    ): UserProfileEntity {
        synchronized(lock) {
            val before = _profileFlow.value
            val after = transform(before).copy(updatedAt = System.currentTimeMillis(), integrityHash = "")
            _profileFlow.value = after
            val receipt = EconomyTransaction(
                transactionId = transactionId,
                operation = operation,
                item = item,
                coinsDelta = after.coins - before.coins,
                itemDelta = itemCount(after, item) - itemCount(before, item),
                coinsAfter = after.coins,
                itemAfter = itemCount(after, item)
            )
            ioExecutor.execute {
                try {
                    if (::db.isInitialized) {
                        drainPendingRetriesOnExecutor()
                        EconomyTransactionRoomWriter(db).apply(after, receipt)
                        _lastWriteFailed.value = false
                    } else {
                        pendingEconomyRetries.offer(after to receipt)
                        _lastWriteFailed.value = true
                        Log.e(TAG, "Economy transaction was not persisted: profile storage unavailable")
                        reportStorageMessage("economy_storage_unavailable", "db uninitialized on updateEconomy")
                    }
                } catch (e: Exception) {
                    pendingEconomyRetries.offer(after to receipt)
                    _lastWriteFailed.value = true
                    Log.e(TAG, "Failed to persist economy transaction", e)
                    reportStorageError("economy_write_failed", e)
                }
            }
            return after
        }
    }

    private fun itemCount(profile: UserProfileEntity, item: String): Int = when (item) {
        Item.COIN -> profile.coins
        Item.COLOR_BALL -> profile.colorBalls
        Item.FIREBALL -> profile.fireballs
        Item.BOMB -> profile.bombs
        else -> 0
    }

    // -------------------------------------------------------------------------
    // Levels, Stars & High Scores
    // -------------------------------------------------------------------------
    /** Bounded queries for the visible map page. Call from an IO coroutine. */
    suspend fun getLevelStars(first: Int, last: Int): Map<Int, Int> = withContext(Dispatchers.IO) {
        if (!::db.isInitialized || first > last) emptyMap()
        else db.levelProgressDao().page(first, last).associate { it.level to it.stars }
    }

    suspend fun getLevelStar(level: Int): Int = withContext(Dispatchers.IO) {
        if (!isStorageReady()) -1 else db.levelProgressDao().get(level)?.stars ?: -1
    }

    suspend fun getLevelHighScore(level: Int): Int = withContext(Dispatchers.IO) {
        if (!isStorageReady()) 0 else db.levelProgressDao().get(level)?.score ?: 0
    }

    suspend fun getThreeStarLevelCount(): Int = withContext(Dispatchers.IO) {
        if (!isStorageReady()) 0 else db.levelProgressDao().countThreeStarLevels()
    }

    /** Serialize the result and wallet change in one database transaction. */
    suspend fun recordLevelResult(level: Int, stars: Int, score: Int): LevelResultReceipt =
        withContext(Dispatchers.IO) {
            if (level !in 1..UserProfileEntity.TOTAL_LEVELS) return@withContext LevelResultReceipt(saved = true)
            if (!isStorageReady()) {
                enqueuePendingLevelResult(level, stars, score)
                return@withContext LevelResultReceipt(saved = false)
            }
            // Debug map access must not advance or overwrite the real profile.
            if (com.ravlal.monkeypop.BuildConfig.DEBUG && !com.ravlal.monkeypop.BuildConfig.RELEASE_LIKE_TEST &&
                level > currentLevel) return@withContext LevelResultReceipt(saved = true)
            synchronized(lock) {
                val before = snapshot
                val result = try {
                    ioExecutor.submit<Pair<UserProfileEntity, LevelResultUpdate>> {
                        val update = LevelResultRoomWriter(db, dao).record(before, level, stars, score)
                        val signed = dao.getProfile() ?: update.profile
                        signed to update
                    }.get()
                } catch (error: Exception) {
                    Log.e(TAG, "Unable to save level result", error)
                    reportStorageError("level_result_save_failed", error)
                    return@synchronized LevelResultReceipt(saved = false)
                }
                _profileFlow.value = result.first
                LevelResultReceipt(
                    saved = true,
                    coinReward = result.second.coinReward,
                    firstClear = result.second.firstClear,
                    milestoneReached = result.second.milestoneReached
                )
            }
        }

    /** Cloud export is performed on IO and reads bounded batches. */
    fun exportCloudProfile(): UserProfileEntity {
        val future = synchronized(lock) {
            val profile = snapshot
            ioExecutor.submit<UserProfileEntity> {
                if (profile.completedLevels == 0 || !isStorageReady()) return@submit profile
                val packed = java.io.ByteArrayOutputStream()
                PackedProgress.write(packed) { after -> db.levelProgressDao().after(after, 1000) }
                profile.copy(levelStarsJson = PackedProgress.PREFIX +
                    android.util.Base64.encodeToString(packed.toByteArray(), android.util.Base64.NO_WRAP))
            }
        }
        return future.get()
    }

    // -------------------------------------------------------------------------
    // Lives & Daily Wheel Timers
    // -------------------------------------------------------------------------
    val lives: Int get() = snapshot.lives
    val livesMillisLeft: Long get() = snapshot.livesMillisLeft
    val livesEndTime: Long get() = snapshot.livesEndTime

    fun updateLives(lives: Int, millisLeft: Long, endTime: Long) {
        update { p ->
            p.copy(
                lives = lives.coerceIn(0, UserProfileEntity.MAX_LIVES),
                livesMillisLeft = millisLeft.coerceAtLeast(0L),
                livesEndTime = endTime.coerceAtLeast(0L)
            )
        }
    }

    val wheelLastSpinTime: Long get() = snapshot.wheelLastSpinTime

    fun setWheelLastSpinTime(timeMillis: Long) {
        update { p -> p.copy(wheelLastSpinTime = timeMillis.coerceAtLeast(0L)) }
    }

    private val isDebugWheelFreeSpinsEnabled: Boolean
        get() = com.ravlal.monkeypop.BuildConfig.DEBUG && !com.ravlal.monkeypop.BuildConfig.RELEASE_LIKE_TEST

    private val debugWheelPrefs by lazy {
        appContext.getSharedPreferences("debug_wheel_override", Context.MODE_PRIVATE)
    }

    private fun debugFreeSpinsUsed(effectiveToday: Long): Int {
        if (!isDebugWheelFreeSpinsEnabled) return Int.MAX_VALUE
        val savedDay = debugWheelPrefs.getLong("day", 0L)
        return if (savedDay == effectiveToday) {
            debugWheelPrefs.getInt("used", 0).coerceAtLeast(0)
        } else {
            0
        }
    }

    private fun recordDebugFreeSpin(effectiveToday: Long) {
        if (!isDebugWheelFreeSpinsEnabled) return
        val nextUsed = debugFreeSpinsUsed(effectiveToday) + 1
        debugWheelPrefs.edit()
            .putLong("day", effectiveToday)
            .putInt("used", nextUsed)
            .apply()
    }

    fun getWheelStatus(nowMillis: Long = System.currentTimeMillis()): WheelStatus {
        val status = WheelDailyPolicy.evaluate(snapshot, nowMillis)
        return if (isDebugWheelFreeSpinsEnabled && debugFreeSpinsUsed(status.effectiveToday) < DEBUG_WHEEL_FREE_SPINS_PER_DAY) {
            status.copy(freeSpinAvailable = true)
        } else {
            status
        }
    }

    /**
     * Atomically records a free or rewarded-ad wheel spin and grants its prize in the
     * same Room transaction. Duplicate transaction IDs return COMMITTED idempotently.
     */
    suspend fun claimWheelSpinDurably(
        name: String,
        delta: Int,
        transactionId: String,
        freeSpin: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): WheelSpinClaimResult = withContext(Dispatchers.IO) {
        if (!isStorageReady() || transactionId.isBlank() || delta <= 0) {
            return@withContext WheelSpinClaimResult.RETRYABLE_FAILURE
        }
        val operation = if (freeSpin) "wheel-free" else "wheel-ad"
        synchronized(lock) {
            try {
                val existing = ioExecutor.submit<Pair<EconomyTransaction?, UserProfileEntity?>> {
                    db.economyTransactionDao().get(transactionId) to dao.getProfile()
                }.get()
                val prior = existing.first
                if (prior != null) {
                    val matchesLegacyOrCurrent =
                        (prior.operation == operation || prior.operation == "wheel-reward") &&
                            prior.item == name &&
                            prior.status == com.ravlal.monkeypop.data.local.STATUS_COMMITTED &&
                            prior.itemDelta == delta &&
                            prior.coinsDelta == if (name == Item.COIN) delta else 0
                    if (matchesLegacyOrCurrent) {
                        existing.second?.let { _profileFlow.value = it }
                        return@synchronized WheelSpinClaimResult.COMMITTED
                    }
                    return@synchronized WheelSpinClaimResult.INELIGIBLE
                }
            } catch (error: Exception) {
                Log.e(TAG, "Unable to check wheel transaction receipt", error)
                reportStorageError("wheel_receipt_check_failed", error)
                return@synchronized WheelSpinClaimResult.RETRYABLE_FAILURE
            }

            val before = snapshot
            val statusBefore = WheelDailyPolicy.evaluate(before, nowMillis)
            val useDebugFreeBypass = freeSpin &&
                isDebugWheelFreeSpinsEnabled &&
                debugFreeSpinsUsed(statusBefore.effectiveToday) < DEBUG_WHEEL_FREE_SPINS_PER_DAY
            val after = if (freeSpin) {
                WheelDailyPolicy.applyFreeSpin(
                    before,
                    name,
                    delta,
                    nowMillis,
                    bypassDailyLimit = useDebugFreeBypass
                )
            } else {
                WheelDailyPolicy.applyAdSpin(before, name, delta, nowMillis)
            } ?: return@synchronized WheelSpinClaimResult.INELIGIBLE

            val receipt = EconomyTransaction(
                transactionId = transactionId,
                operation = operation,
                item = name,
                coinsDelta = after.coins - before.coins,
                itemDelta = itemCount(after, name) - itemCount(before, name),
                coinsAfter = after.coins,
                itemAfter = itemCount(after, name),
                status = com.ravlal.monkeypop.data.local.STATUS_COMMITTED
            )
            try {
                val result = ioExecutor.submit<EconomyTransactionRoomWriter.Result> {
                    EconomyTransactionRoomWriter(db).apply(after, receipt)
                }.get()
                if (result.status == EconomyTransactionRoomWriter.Status.APPLIED ||
                    result.status == EconomyTransactionRoomWriter.Status.DUPLICATE
                ) {
                    if (useDebugFreeBypass && result.status == EconomyTransactionRoomWriter.Status.APPLIED) {
                        recordDebugFreeSpin(statusBefore.effectiveToday)
                    }
                    result.persistedProfile?.let { _profileFlow.value = it }
                    WheelSpinClaimResult.COMMITTED
                } else {
                    WheelSpinClaimResult.RETRYABLE_FAILURE
                }
            } catch (error: Exception) {
                Log.e(TAG, "Durable wheel spin transaction failed", error)
                reportStorageError("wheel_durable_tx_failed", error)
                WheelSpinClaimResult.RETRYABLE_FAILURE
            }
        }
    }

    /** Runs a verified wheel payout independently of Activity recreation; retries only transient failures. */
    fun enqueueWheelSpinTransaction(
        name: String,
        delta: Int,
        transactionId: String,
        freeSpin: Boolean,
        onComplete: (WheelSpinClaimResult) -> Unit = {}
    ) {
        economyWorkScope.launch {
            var outcome = WheelSpinClaimResult.RETRYABLE_FAILURE
            repeat(3) { attempt ->
                if (outcome == WheelSpinClaimResult.RETRYABLE_FAILURE) {
                    outcome = claimWheelSpinDurably(name, delta, transactionId, freeSpin)
                    if (outcome == WheelSpinClaimResult.RETRYABLE_FAILURE && attempt < 2) {
                        delay(250L * (attempt + 1))
                    }
                }
            }
            withContext(Dispatchers.Main.immediate) { onComplete(outcome) }
        }
    }

    private val dailyGuardPrefs by lazy {
        appContext.getSharedPreferences("daily_login_guard", Context.MODE_PRIVATE)
    }

    private fun currentBootCount(): Int = try {
        android.provider.Settings.Global.getInt(
            appContext.contentResolver,
            android.provider.Settings.Global.BOOT_COUNT,
            -1
        )
    } catch (_: Exception) {
        -1
    }

    private fun loadDailyClockGuard(
        nowElapsedMillis: Long = android.os.SystemClock.elapsedRealtime()
    ): DailyClockGuard {
        val lastWall = dailyGuardPrefs.getLong("last_claim_wall_ms", 0L)
        val savedElapsed = dailyGuardPrefs.getLong("last_claim_elapsed_ms", -1L)
        val savedBoot = dailyGuardPrefs.getInt("last_claim_boot_count", -1)
        val lastEpochDay = dailyGuardPrefs.getLong("last_claim_epoch_day", 0L)
        val sameBoot = savedBoot >= 0 && savedBoot == currentBootCount() && savedElapsed >= 0L
        return DailyClockGuard(
            lastClaimWallMillis = lastWall,
            lastClaimElapsedMillis = if (sameBoot) savedElapsed else null,
            nowElapsedMillis = nowElapsedMillis,
            lastClaimEpochDay = lastEpochDay
        )
    }

    private fun recordDailyClockClaim(
        nowMillis: Long,
        nowElapsedMillis: Long,
        epochDay: Long
    ) {
        val prevWall = dailyGuardPrefs.getLong("last_claim_wall_ms", 0L)
        val prevDay = dailyGuardPrefs.getLong("last_claim_epoch_day", 0L)
        dailyGuardPrefs.edit()
            .putLong("last_claim_wall_ms", maxOf(prevWall, nowMillis))
            .putLong("last_claim_elapsed_ms", nowElapsedMillis)
            .putInt("last_claim_boot_count", currentBootCount())
            .putLong("last_claim_epoch_day", maxOf(prevDay, epochDay))
            .apply()
    }

    fun getDailyLoginStatus(nowMillis: Long = System.currentTimeMillis()): DailyLoginStatus =
        DailyLoginPolicy.evaluate(
            profile = snapshot,
            nowMillis = nowMillis,
            clockGuard = loadDailyClockGuard()
        )

    /** Atomically updates synced Daily Mission state inside the encrypted Room profile. */
    internal fun updateDailyMissions(
        transform: (UserProfileEntity) -> UserProfileEntity
    ): UserProfileEntity = update { current ->
        val next = transform(current)
        sanitizeLoadedProfile(next)
    }

    /** Atomically claims today's reward (1x or 2x via ad) or recovers 1 missed day (via ad). */
    suspend fun claimDailyLoginDurably(
        dayIndex: Int,
        multiplier: Int,
        isRecovery: Boolean,
        transactionId: String,
        nowMillis: Long = System.currentTimeMillis(),
        expectedCycle: Int? = null
    ): Boolean {
        val nowElapsed = android.os.SystemClock.elapsedRealtime()
        val clockGuard = loadDailyClockGuard(nowElapsed)
        val status = DailyLoginPolicy.evaluate(snapshot, nowMillis, clockGuard = clockGuard)
        if (expectedCycle != null && status.cycle != expectedCycle) return false
        if (status.clockTamperDetected) return false
        val reward = status.entries.getOrNull(dayIndex)?.reward ?: return false
        val primaryDelta = (reward.amount.toLong() * multiplier).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val operation = when {
            isRecovery -> "daily-login-recover"
            multiplier == 2 -> "daily-login-2x"
            else -> "daily-login-claim"
        }
        val committed = commitItemTransaction(
            item = reward.item,
            operation = operation,
            transactionId = transactionId,
            duplicateMatches = { receipt ->
                receipt.status == com.ravlal.monkeypop.data.local.STATUS_COMMITTED &&
                    receipt.itemDelta == primaryDelta
            }
        ) { profile ->
            DailyLoginPolicy.applyClaim(
                profile = profile,
                dayIndex = dayIndex,
                multiplier = multiplier,
                isRecovery = isRecovery,
                nowMillis = nowMillis,
                clockGuard = clockGuard,
                expectedCycle = expectedCycle
            )
        }
        if (committed) {
            recordDailyClockClaim(
                nowMillis = nowMillis,
                nowElapsedMillis = nowElapsed,
                epochDay = status.effectiveToday
            )
        }
        return committed
    }

    // -------------------------------------------------------------------------
    // Tutorials
    // -------------------------------------------------------------------------
    fun isTutorialSeen(level: Int): Boolean {
        val arr = parseJsonArray(snapshot.seenTutorialsJson)
        for (i in 0 until arr.length()) {
            if (arr.optInt(i) == level) return true
        }
        return false
    }

    fun markTutorialSeen(level: Int) {
        if (level != -1 && level !in UserProfileEntity.STARTING_LEVEL..UserProfileEntity.TOTAL_LEVELS) return
        update { p ->
            val arr = parseJsonArray(p.seenTutorialsJson)
            var found = false
            for (i in 0 until arr.length()) {
                if (arr.optInt(i) == level) {
                    found = true
                    break
                }
            }
            if (!found) arr.put(level)
            p.copy(seenTutorialsJson = arr.toString())
        }
    }

    /** Marks a booster tutorial as seen and grants its one-time item in the same profile update. */
    fun claimTutorialReward(level: Int, itemName: String): Boolean {
        if (level !in UserProfileEntity.STARTING_LEVEL..UserProfileEntity.TOTAL_LEVELS ||
            itemName !in setOf(Item.COLOR_BALL, Item.FIREBALL, Item.BOMB)
        ) return false

        var claimed = false
        update { p ->
            val arr = parseJsonArray(p.seenTutorialsJson)
            val alreadySeen = (0 until arr.length()).any { arr.optInt(it) == level }
            if (alreadySeen) return@update p
            claimed = true
            arr.put(level)
            val nextCount = { count: Int ->
                (count.toLong() + 1L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            }
            val withReward = when (itemName) {
                Item.COLOR_BALL -> p.copy(colorBalls = nextCount(p.colorBalls))
                Item.FIREBALL -> p.copy(fireballs = nextCount(p.fireballs))
                else -> p.copy(bombs = nextCount(p.bombs))
            }
            withReward.copy(seenTutorialsJson = arr.toString())
        }
        return claimed
    }

    // -------------------------------------------------------------------------
    // Settings & Identity
    // -------------------------------------------------------------------------
    var isHintEnabled: Boolean
        get() = false
        set(_) { update { p -> p.copy(hintEnabled = false) } }

    var isMusicEnabled: Boolean
        get() = snapshot.musicEnabled
        set(value) { update { p -> p.copy(musicEnabled = value) } }

    var isSoundEnabled: Boolean
        get() = snapshot.soundEnabled
        set(value) { update { p -> p.copy(soundEnabled = value) } }

    var isHapticsEnabled: Boolean
        get() = snapshot.hapticsEnabled
        set(value) { update { p -> p.copy(hapticsEnabled = value) } }

    var isReducedMotionEnabled: Boolean
        get() = snapshot.reducedMotionEnabled
        set(value) { update { p -> p.copy(reducedMotionEnabled = value) } }

    var isColorAssistEnabled: Boolean
        get() = snapshot.colorAssistEnabled
        set(value) { update { p -> p.copy(colorAssistEnabled = value) } }

    var playerName: String
        get() = snapshot.playerName
        set(value) {
            savePlayerName(value)
        }

    fun savePlayerName(value: String): Boolean {
        val name = value.filter { it.isLetter() }.take(UserProfileEntity.MAX_PLAYER_NAME_LENGTH)
        if (name.isEmpty()) return false
        update { p -> p.copy(playerName = name, profileNameSet = true) }
        return true
    }

    private fun parseJsonObject(raw: String): JSONObject =
        try {
            JSONObject(raw)
        } catch (error: Exception) {
            reportStorageError("profile_json_object_corrupt", error)
            JSONObject()
        }

    private fun parseJsonArray(raw: String): JSONArray =
        try {
            JSONArray(raw)
        } catch (error: Exception) {
            reportStorageError("profile_json_array_corrupt", error)
            JSONArray()
        }

    companion object {
        private const val TAG = "UserProfileRepository"
        private const val DEBUG_WHEEL_FREE_SPINS_PER_DAY = 1_000

        @Volatile
        private var instance: UserProfileRepository? = null

        @JvmStatic
        fun getInstance(context: Context): UserProfileRepository {
            return instance ?: synchronized(this) {
                instance ?: UserProfileRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
