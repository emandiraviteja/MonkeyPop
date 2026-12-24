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
import kotlinx.coroutines.withContext
import com.ravlal.monkeypop.data.local.LegacyDataMigrator
import com.ravlal.monkeypop.data.local.MonkeyPopDatabase
import com.ravlal.monkeypop.data.local.UserProfileDao
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.security.SecureKeyStoreManager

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
                loadOrMigrateProfile()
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
        val safe = num.coerceAtLeast(0)
        update { p ->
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
        update { p ->
            fun addSafely(current: Int): Int =
                (current.toLong() + delta).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
            when (name) {
                Item.COIN -> p.copy(coins = addSafely(p.coins))
                Item.COLOR_BALL -> p.copy(colorBalls = addSafely(p.colorBalls))
                Item.FIREBALL -> p.copy(fireballs = addSafely(p.fireballs))
                Item.BOMB -> p.copy(bombs = addSafely(p.bombs))
                else -> p
            }
        }
    }

    fun spendCoins(amount: Int): Boolean {
        if (amount < 0) return false
        synchronized(lock) {
            if (_profileFlow.value.coins < amount) return false
            update { p -> p.copy(coins = p.coins - amount) }
            return true
        }
    }

    /** Atomically charges a shop price and grants one item in the same profile write. */
    fun purchaseItem(name: String, price: Int): Boolean {
        if (price < 0 || name !in setOf(Item.COLOR_BALL, Item.FIREBALL, Item.BOMB)) return false
        synchronized(lock) {
            val current = _profileFlow.value
            if (current.coins < price) return false
            update { p ->
                val nextCount = { count: Int ->
                    (count.toLong() + 1L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                }
                when (name) {
                    Item.COLOR_BALL -> p.copy(coins = p.coins - price, colorBalls = nextCount(p.colorBalls))
                    Item.FIREBALL -> p.copy(coins = p.coins - price, fireballs = nextCount(p.fireballs))
                    Item.BOMB -> p.copy(coins = p.coins - price, bombs = nextCount(p.bombs))
                    else -> p
                }
            }
            return true
        }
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
    suspend fun recordLevelResult(level: Int, stars: Int, score: Int): Int =
        withContext(Dispatchers.IO) {
            if (level !in 1..UserProfileEntity.TOTAL_LEVELS) return@withContext 0
            // Debug map access must not advance or overwrite the real profile.
            if (appContext.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0 &&
                level > currentLevel) return@withContext 0
            synchronized(lock) {
                val before = snapshot
                val result = try {
                    ioExecutor.submit<Pair<UserProfileEntity, Int>> {
                        var signed = before
                        var reward = 0
                        db.runInTransaction {
                            val progress = db.levelProgressDao()
                            val previous = progress.get(level)
                            val newStars = maxOf(previous?.stars ?: 0, stars.coerceIn(0, 3))
                            val newScore = maxOf(previous?.score ?: 0, score.coerceAtLeast(0))
                            reward = if (previous == null) com.ravlal.monkeypop.data.local.UserProfileEntity.LEVEL_WIN_REWARD else 0
                            progress.put(LevelProgress(level, newStars, newScore))
                            val increase = (newScore - (previous?.score ?: 0)).toLong()
                            val updated = before.copy(
                                updatedAt = System.currentTimeMillis(),
                                coins = (before.coins.toLong() + reward).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                                currentLevel = maxOf(before.currentLevel, (level.toLong() + 1).coerceAtMost(UserProfileEntity.TOTAL_LEVELS.toLong()).toInt()),
                                completedLevels = if (previous == null) (before.completedLevels.toLong() + 1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt() else before.completedLevels,
                                totalStars = (before.totalStars.toLong() + newStars - (previous?.stars ?: 0)).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
                                totalScore = if (before.totalScore > Long.MAX_VALUE - increase) Long.MAX_VALUE else before.totalScore + increase
                            )
                            signed = updated.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(updated))
                            dao.upsertProfile(signed)
                        }
                        signed to reward
                    }.get()
                } catch (error: Exception) {
                    Log.e(TAG, "Unable to save level result", error)
                    return@synchronized -1
                }
                _profileFlow.value = result.first
                result.second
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
        get() = snapshot.hintEnabled
        set(value) { update { p -> p.copy(hintEnabled = value) } }

    var isMusicEnabled: Boolean
        get() = snapshot.musicEnabled
        set(value) { update { p -> p.copy(musicEnabled = value) } }

    var isSoundEnabled: Boolean
        get() = snapshot.soundEnabled
        set(value) { update { p -> p.copy(soundEnabled = value) } }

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
