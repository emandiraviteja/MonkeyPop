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
import java.util.UUID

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

    val snapshot: UserProfileEntity
        get() = _profileFlow.value

    /** Enqueue on the repository-owned worker so Activity recreation cannot cancel the write. */
    fun recordOfflineAttemptStarted() {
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
        ioExecutor.submit<OfflineAnalytics?> { db.offlineAnalyticsDao().get() }.get()
    }

    suspend fun saveActiveGameCheckpoint(level: Int, payload: String): Boolean = withContext(Dispatchers.IO) {
        if (level !in 1..UserProfileEntity.TOTAL_LEVELS || payload.isBlank() || payload.length > 256_000) {
            return@withContext false
        }
        try {
            ioExecutor.submit {
                db.activeGameCheckpointDao().put(
                    ActiveGameCheckpoint(level = level, formatVersion = ActiveGameCheckpoint.CURRENT_FORMAT,
                        payload = payload, savedAtMillis = System.currentTimeMillis())
                )
            }.get()
            true
        } catch (error: Exception) {
            Log.e(TAG, "Unable to persist active-game checkpoint", error)
            false
        }
    }

    suspend fun getActiveGameCheckpoint(): ActiveGameCheckpoint? = withContext(Dispatchers.IO) {
        try {
            ioExecutor.submit<ActiveGameCheckpoint?> { db.activeGameCheckpointDao().get() }.get()
                ?.takeIf { it.formatVersion == ActiveGameCheckpoint.CURRENT_FORMAT &&
                    it.level in 1..UserProfileEntity.TOTAL_LEVELS && it.payload.length <= 256_000 }
        } catch (error: Exception) {
            Log.e(TAG, "Unable to read active-game checkpoint", error)
            null
        }
    }

    suspend fun clearActiveGameCheckpoint() = withContext(Dispatchers.IO) {
        runCatching { ioExecutor.submit { db.activeGameCheckpointDao().clear() }.get() }
            .onFailure { Log.e(TAG, "Unable to clear active-game checkpoint", it) }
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
                Log.e(TAG, "Failed to recreate encrypted profile storage", persistError)
            }
            fallback
        }
        _profileFlow.value = initial
    }

    private fun loadOrMigrateProfile(): UserProfileEntity {
        val existing = dao.getProfile()
        if (existing != null) {
            val integrityValid = SecureKeyStoreManager.verifyIntegrityHash(existing)
            if (!integrityValid) {
                wasTampered = true
                Log.w(TAG, "UserProfile integrity hash mismatch detected!")
            }
            val safe = sanitizeLoadedProfile(existing)
            if (safe != existing || !integrityValid) {
                val normalizedFields = safe.copy(updatedAt = System.currentTimeMillis())
                val normalized = normalizedFields.copy(
                    integrityHash = SecureKeyStoreManager.computeIntegrityHash(normalizedFields)
                )
                dao.upsertProfile(normalized)
                return normalized
            }
            return existing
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
            coins = profile.coins.coerceAtLeast(0),
            colorBalls = profile.colorBalls.coerceAtLeast(0),
            fireballs = profile.fireballs.coerceAtLeast(0),
            bombs = profile.bombs.coerceAtLeast(0),
            lives = safeLives,
            livesMillisLeft = profile.livesMillisLeft.coerceIn(0L, UserProfileEntity.LIVES_RECHARGE_INTERVAL_MS),
            livesEndTime = profile.livesEndTime.coerceAtLeast(0L),
            wheelLastSpinTime = profile.wheelLastSpinTime.coerceAtLeast(0L),
            dailyCycle = profile.dailyCycle.coerceAtLeast(1),
            dailyStartDay = profile.dailyStartDay.coerceAtLeast(0L),
            dailyClaimedMask = profile.dailyClaimedMask and DailyLoginPolicy.FULL_MASK,
            dailyRecoveriesUsed = profile.dailyRecoveriesUsed.coerceIn(0, DailyLoginPolicy.MAX_RECOVERIES_PER_CYCLE),
            dailyLastSeenDay = profile.dailyLastSeenDay.coerceAtLeast(0L),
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
                    if (::dao.isInitialized) dao.upsertProfile(
                        signed.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(signed))
                    )
                    else Log.e(TAG, "Profile storage is unavailable; queued update was not persisted")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to persist encrypted user profile", e)
                }
            }
        }
        return signed
    }

    /** Replace local progress and profile atomically. Called from the cloud IO dispatcher. */
    fun restoreCloudProfileDurably(expected: UserProfileEntity, restored: UserProfileEntity): Boolean {
        synchronized(lock) {
            if (snapshot != expected || !::dao.isInitialized) return false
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
                false
            }
        }
    }

    /** Wait briefly for writes already queued by the UI/game thread to finish. */
    fun flushPendingWrites(timeoutMillis: Long = 2_000L): Boolean {
        return try {
            ioExecutor.submit {}.get(timeoutMillis, TimeUnit.MILLISECONDS)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Timed out waiting for profile writes to finish", e)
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

    /** Apply a shop purchase only after the wallet and receipt are committed to Room. */
    suspend fun purchaseItemDurably(name: String, price: Int, transactionId: String): Boolean =
        commitItemTransaction(name, "purchase", transactionId, duplicateMatches = {
            it.status == com.ravlal.monkeypop.data.local.STATUS_COMMITTED &&
                it.coinsDelta == -price && it.itemDelta == 1
        }) { profile ->
            EconomyPolicy.purchase(profile, name, price)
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
            if (amount <= 0 || transactionId.isBlank()) return@withContext RecoveryPurchaseOutcome.RETRYABLE_FAILURE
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
        if (transactionId.isBlank()) return@withContext false
        synchronized(lock) {
            try {
                val result = ioExecutor.submit<EconomyTransactionRoomWriter.Result> {
                    EconomyTransactionRoomWriter(db).settleRecoveryPurchase(transactionId)
                }.get()
                result.status == EconomyTransactionRoomWriter.Status.SETTLED
            } catch (error: Exception) {
                Log.e(TAG, "Unable to settle recovery purchase", error)
                false
            }
        }
    }

    /** Refunds unconsumed recovery offers after a new activity/process starts. */
    suspend fun recoverInterruptedRecoveryPurchases() = withContext(Dispatchers.IO) {
        synchronized(lock) {
            try {
                val profile = ioExecutor.submit<UserProfileEntity?> {
                    EconomyTransactionRoomWriter(db).refundInterruptedRecoveryPurchases()
                }.get()
                profile?.let { _profileFlow.value = it }
            } catch (error: Exception) {
                Log.e(TAG, "Unable to recover interrupted coin offer", error)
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
        if (transactionId.isBlank()) return@withContext false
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
                    if (::db.isInitialized) EconomyTransactionRoomWriter(db).apply(after, receipt)
                    else Log.e(TAG, "Economy transaction was not persisted: profile storage unavailable")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to persist economy transaction", e)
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
        db.levelProgressDao().get(level)?.stars ?: -1
    }

    suspend fun getLevelHighScore(level: Int): Int = withContext(Dispatchers.IO) {
        db.levelProgressDao().get(level)?.score ?: 0
    }

    /** Serialize the result and wallet change in one database transaction. */
    suspend fun recordLevelResult(level: Int, stars: Int, score: Int): LevelResultReceipt =
        withContext(Dispatchers.IO) {
            if (level !in 1..UserProfileEntity.TOTAL_LEVELS) return@withContext LevelResultReceipt(saved = true)
            // Debug map access must not advance or overwrite the real profile.
            if (appContext.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0 &&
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
                if (profile.completedLevels == 0) return@submit profile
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

    fun getDailyLoginStatus(nowMillis: Long = System.currentTimeMillis()): DailyLoginStatus =
        DailyLoginPolicy.evaluate(snapshot, nowMillis)

    /** Atomically claims today's reward (1x or 2x via ad) or recovers 1 missed day (via ad). */
    suspend fun claimDailyLoginDurably(
        dayIndex: Int,
        multiplier: Int,
        isRecovery: Boolean,
        transactionId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val status = DailyLoginPolicy.evaluate(snapshot, nowMillis)
        val reward = status.entries.getOrNull(dayIndex)?.reward ?: return false
        val primaryDelta = (reward.amount.toLong() * multiplier).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val operation = when {
            isRecovery -> "daily-login-recover"
            multiplier == 2 -> "daily-login-2x"
            else -> "daily-login-claim"
        }
        return commitItemTransaction(
            item = reward.item,
            operation = operation,
            transactionId = transactionId,
            duplicateMatches = { receipt ->
                receipt.status == com.ravlal.monkeypop.data.local.STATUS_COMMITTED &&
                    receipt.itemDelta == primaryDelta
            }
        ) { profile ->
            DailyLoginPolicy.applyClaim(profile, dayIndex, multiplier, isRecovery, nowMillis)
        }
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
        get() = false
        set(_) { update { p -> p.copy(hapticsEnabled = false) } }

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
        try { JSONObject(raw) } catch (_: Exception) { JSONObject() }

    private fun parseJsonArray(raw: String): JSONArray =
        try { JSONArray(raw) } catch (_: Exception) { JSONArray() }

    companion object {
        private const val TAG = "UserProfileRepository"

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
