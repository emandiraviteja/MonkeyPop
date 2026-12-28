package com.ravlal.monkeypop.services.cloud

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import android.util.Base64
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.snapshot.SnapshotMetadataChange
import com.google.android.gms.games.snapshot.Snapshot
import com.google.android.gms.games.SnapshotsClient
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import com.google.android.gms.tasks.Tasks
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.repository.UserProfileRepository
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Event
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Parameter
import com.ravlal.monkeypop.services.diagnostics.CrashReporter
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Serializes a single profile snapshot. Unrelated local and cloud saves are never overwritten.
 * A network connection is required for the first lookup so a new local save cannot replace
 * an existing cloud save merely because the device was offline.
 */
internal class PlayGamesCloudSave(
    private val activity: Activity,
    private val repository: UserProfileRepository
) {
    private val preferences = activity.getSharedPreferences("play_games_cloud_sync", Context.MODE_PRIVATE)
    private var cachedProfile: UserProfileEntity? = null
    private var cachedData: String? = null
    private val reportedErrorKeys = ConcurrentHashMap.newKeySet<String>()
    private val _syncState = MutableStateFlow(SyncState.IDLE)
    val syncState = _syncState.asStateFlow()

    private fun reportCloudError(key: String, error: Throwable) {
        if (reportedErrorKeys.add(key)) {
            CrashReporter.recordNonFatal("cloud_$key", error, mapOf("cloud_op" to key))
        }
    }

    private fun localPayload(profile: UserProfileEntity): String {
        if (cachedProfile === profile) cachedData?.let { return it }
        val data = CloudProfileCodec.encode(repository.exportCloudProfile())
        if (repository.snapshot === profile) {
            cachedProfile = profile
            cachedData = data
        }
        return data
    }

    suspend fun sync(): Result = syncMutex.withLock { withContext(Dispatchers.IO) {
        if (!hasValidatedNetwork()) {
            _syncState.value = SyncState.OFFLINE
            return@withContext Result.Offline
        }
        _syncState.value = SyncState.SYNCING
        try {
            val authenticated = await(PlayGames.getGamesSignInClient(activity).isAuthenticated)
            if (!authenticated.isAuthenticated) {
                _syncState.value = SyncState.NOT_SIGNED_IN
                return@withContext Result.NotSignedIn
            }
            AnalyticsTracker.log(Event.CLOUD_SYNC_STARTED)
            val playerId = await(PlayGames.getPlayersClient(activity).currentPlayerId)
            val previousPlayer = preferences.getString("player", null)
            if (previousPlayer != null && previousPlayer != playerId) {
                AnalyticsTracker.log(Event.CLOUD_CONFLICT_DETECTED, mapOf(Parameter.REASON to "player_changed"))
                _syncState.value = SyncState.CONFLICT
                return@withContext conflict()
            }

            val client = PlayGames.getSnapshotsClient(activity)
            val opened = await(client.open(SAVE_NAME, true))
            if (opened.isConflict) {
                AnalyticsTracker.log(Event.CLOUD_CONFLICT_DETECTED, mapOf(Parameter.REASON to "snapshot_conflict"))
                _syncState.value = SyncState.CONFLICT
                return@withContext conflict()
            }
            val snapshot = opened.data ?: run {
                AnalyticsTracker.log(Event.CLOUD_SYNC_FAILED, mapOf(Parameter.ERROR_CODE to "snapshot_null"))
                _syncState.value = SyncState.UNAVAILABLE
                return@withContext Result.Unavailable
            }
            var closed = false
            try {
                val bytes = readPayload(snapshot, client)
                require(bytes.size <= MAX_SAVE_BYTES) { "Cloud save is too large" }
                val remote = bytes.toString(Charsets.UTF_8)
                val local = repository.snapshot
                val localData = localPayload(local)
                val previousData = preferences.getString("last_cloud_fingerprint", null)
                val remoteFingerprint = fingerprint(remote)
                val localFingerprint = fingerprint(localData)

                // Refuse to overwrite unknown formats or incompatible future versions.
                val remoteProfile = if (remote.isNotEmpty()) CloudProfileCodec.decode(remote) else null
                when (CloudSavePolicy.decide(
                    remoteExists = remote.isNotEmpty(),
                    localIsFresh = CloudRestoreGuard.isFresh(local),
                    localFingerprint = localFingerprint,
                    remoteFingerprint = remoteFingerprint,
                    lastSyncedFingerprint = previousData
                )) {
                    CloudSavePolicy.Decision.ASK_TO_RESTORE -> {
                        AnalyticsTracker.log(
                            Event.CLOUD_SYNC_COMPLETED,
                            mapOf(Parameter.SYNC_RESULT to "restore_available")
                        )
                        _syncState.value = SyncState.RESTORE_AVAILABLE
                        return@withContext Result.RestoreAvailable
                    }
                    CloudSavePolicy.Decision.RESTORE_REMOTE -> {
                        val profile = remoteProfile ?: run {
                            AnalyticsTracker.log(Event.CLOUD_CONFLICT_DETECTED, mapOf(Parameter.REASON to "decode_null"))
                            _syncState.value = SyncState.CONFLICT
                            return@withContext conflict()
                        }
                        if (!repository.restoreCloudProfileDurably(local, profile)) {
                            AnalyticsTracker.log(Event.CLOUD_CONFLICT_DETECTED, mapOf(Parameter.REASON to "restore_rejected"))
                            _syncState.value = SyncState.CONFLICT
                            return@withContext conflict()
                        }
                        repository.clearActiveGameCheckpoint()
                        preferences.edit().putString("player", playerId)
                            .putString("last_cloud_fingerprint", remoteFingerprint).commit()
                        AnalyticsTracker.log(
                            Event.CLOUD_SYNC_COMPLETED,
                            mapOf(Parameter.SYNC_RESULT to "restored")
                        )
                        _syncState.value = SyncState.SYNCED
                        PlayGamesStats.submitHighestLevel(
                            activity = activity,
                            completedLevels = repository.snapshot.completedLevels,
                            totalStars = repository.snapshot.totalStars,
                            threeStarLevels = repository.getThreeStarLevelCount()
                        )
                        return@withContext Result.Restored
                    }
                    CloudSavePolicy.Decision.CONFLICT -> {
                        // Both devices may have spent coins. Don't guess which balance is correct.
                        AnalyticsTracker.log(Event.CLOUD_CONFLICT_DETECTED, mapOf(Parameter.REASON to "diverged"))
                        _syncState.value = SyncState.CONFLICT
                        return@withContext conflict()
                    }
                    CloudSavePolicy.Decision.SYNCHRONIZED -> {
                        preferences.edit().putString("player", playerId)
                            .putString("last_cloud_fingerprint", remoteFingerprint).commit()
                        AnalyticsTracker.log(
                            Event.CLOUD_SYNC_COMPLETED,
                            mapOf(Parameter.SYNC_RESULT to "synced")
                        )
                        _syncState.value = SyncState.SYNCED
                        PlayGamesStats.submitHighestLevel(
                            activity = activity,
                            completedLevels = repository.snapshot.completedLevels,
                            totalStars = repository.snapshot.totalStars,
                            threeStarLevels = repository.getThreeStarLevelCount()
                        )
                        return@withContext Result.Synced
                    }
                    CloudSavePolicy.Decision.UPLOAD_LOCAL -> Unit
                }

                // A sign-in switch while the snapshot was open must not copy profiles across accounts.
                if (await(PlayGames.getPlayersClient(activity).currentPlayerId) != playerId) {
                    AnalyticsTracker.log(Event.CLOUD_CONFLICT_DETECTED, mapOf(Parameter.REASON to "player_switched"))
                    _syncState.value = SyncState.CONFLICT
                    return@withContext conflict()
                }
                if (!writePayload(snapshot, client, localData)) {
                    AnalyticsTracker.log(Event.CLOUD_SYNC_FAILED, mapOf(Parameter.ERROR_CODE to "write_failed"))
                    _syncState.value = SyncState.UNAVAILABLE
                    return@withContext Result.Unavailable
                }
                await(client.commitAndClose(snapshot, SnapshotMetadataChange.EMPTY_CHANGE))
                closed = true
                preferences.edit().putString("player", playerId)
                    .putString("last_cloud_fingerprint", localFingerprint).commit()
                AnalyticsTracker.log(
                    Event.CLOUD_SYNC_COMPLETED,
                    mapOf(Parameter.SYNC_RESULT to "uploaded")
                )
                _syncState.value = SyncState.SYNCED
                PlayGamesStats.submitHighestLevel(
                    activity = activity,
                    completedLevels = repository.snapshot.completedLevels,
                    totalStars = repository.snapshot.totalStars,
                    threeStarLevels = repository.getThreeStarLevelCount()
                )
                Result.Synced
            } finally {
                if (!closed) {
                    try { await(client.discardAndClose(snapshot)) }
                    catch (error: Exception) {
                        Log.w(TAG, "Could not close cloud snapshot", error)
                        reportCloudError("sync_discard_failed", error)
                    }
                }
            }
        } catch (error: Exception) {
            Log.w(TAG, "Cloud sync unavailable", error)
            AnalyticsTracker.log(
                Event.CLOUD_SYNC_FAILED,
                mapOf(Parameter.ERROR_CODE to error.javaClass.simpleName)
            )
            reportCloudError("sync_failed", error)
            _syncState.value = SyncState.UNAVAILABLE
            Result.Unavailable
        }
    }

    }

    /** Explicit destructive test reset: replace the cloud first, then the unchanged local profile. */
    suspend fun resetForTesting(): Result = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            if (!hasValidatedNetwork()) return@withContext Result.Offline
            try {
                if (!await(PlayGames.getGamesSignInClient(activity).isAuthenticated).isAuthenticated) {
                    return@withContext Result.NotSignedIn
                }
                val playerId = await(PlayGames.getPlayersClient(activity).currentPlayerId)
                val previousPlayer = preferences.getString("player", null)
                if (previousPlayer != null && previousPlayer != playerId) return@withContext Result.Conflict
                val expectedLocal = repository.snapshot
                val fresh = UserProfileEntity()
                val data = CloudProfileCodec.encode(fresh)
                val client = PlayGames.getSnapshotsClient(activity)
                val opened = await(client.open(SAVE_NAME, true))
                if (opened.isConflict) return@withContext Result.Conflict
                val snapshot = opened.data ?: return@withContext Result.Unavailable
                var closed = false
                try {
                    val oldData = readPayload(snapshot, client)
                    require(oldData.size <= MAX_SAVE_BYTES)
                    if (oldData.isNotEmpty()) CloudProfileCodec.decode(oldData.toString(Charsets.UTF_8))
                    if (repository.snapshot != expectedLocal ||
                        await(PlayGames.getPlayersClient(activity).currentPlayerId) != playerId) {
                        return@withContext Result.Conflict
                    }
                    if (!writePayload(snapshot, client, data)) {
                        return@withContext Result.Unavailable
                    }
                    await(client.commitAndClose(snapshot, SnapshotMetadataChange.EMPTY_CHANGE))
                    closed = true
                    if (!repository.restoreCloudProfileDurably(expectedLocal, fresh)) return@withContext Result.Conflict
                    preferences.edit().putString("player", playerId)
                        .putString("last_cloud_fingerprint", fingerprint(data)).commit()
                    Result.Restored
                } finally {
                    if (!closed) {
                        try { await(client.discardAndClose(snapshot)) }
                        catch (error: Exception) {
                            Log.w(TAG, "Could not close reset snapshot", error)
                            reportCloudError("reset_discard_failed", error)
                        }
                    }
                }
            } catch (error: Exception) {
                Log.w(TAG, "Test reset unavailable", error)
                reportCloudError("reset_failed", error)
                Result.Unavailable
            }
        }
    }

    /** Show a cloud profile for an explicit choice without changing either copy. */
    suspend fun readCloudProfile(): UserProfileEntity? = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            try {
                if (!hasValidatedNetwork() ||
                    !await(PlayGames.getGamesSignInClient(activity).isAuthenticated).isAuthenticated) {
                    return@withContext null
                }
                val playerId = await(PlayGames.getPlayersClient(activity).currentPlayerId)
                val previousPlayer = preferences.getString("player", null)
                if (previousPlayer != null && previousPlayer != playerId) return@withContext null
                val client = PlayGames.getSnapshotsClient(activity)
                val opened = await(client.open(SAVE_NAME, false))
                if (opened.isConflict) return@withContext null
                val snapshot = opened.data ?: return@withContext null
                try {
                    val bytes = readPayload(snapshot, client)
                    require(bytes.isNotEmpty() && bytes.size <= MAX_SAVE_BYTES)
                    CloudProfileCodec.decode(bytes.toString(Charsets.UTF_8))
                } finally {
                    await(client.discardAndClose(snapshot))
                }
            } catch (error: Exception) {
                Log.w(TAG, "Unable to inspect cloud profile", error)
                reportCloudError("read_profile_failed", error)
                null
            }
        }
    }

    /** Re-read both copies and restore only the exact version the player selected. */
    suspend fun restoreChosenCloud(
        expectedLocal: UserProfileEntity,
        expectedCloud: UserProfileEntity
    ): Result = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            try {
                if (!hasValidatedNetwork() ||
                    !await(PlayGames.getGamesSignInClient(activity).isAuthenticated).isAuthenticated) {
                    return@withContext Result.Unavailable
                }
                val playerId = await(PlayGames.getPlayersClient(activity).currentPlayerId)
                val previousPlayer = preferences.getString("player", null)
                if (previousPlayer != null && previousPlayer != playerId) return@withContext Result.Conflict
                val client = PlayGames.getSnapshotsClient(activity)
                val opened = await(client.open(SAVE_NAME, false))
                if (opened.isConflict) return@withContext Result.Conflict
                val snapshot = opened.data ?: return@withContext Result.Unavailable
                try {
                    val bytes = readPayload(snapshot, client)
                    require(bytes.isNotEmpty() && bytes.size <= MAX_SAVE_BYTES)
                    val raw = bytes.toString(Charsets.UTF_8)
                    val cloud = CloudProfileCodec.decode(raw)
                    if (cloud != expectedCloud ||
                        await(PlayGames.getPlayersClient(activity).currentPlayerId) != playerId ||
                        !repository.restoreCloudProfileDurably(expectedLocal, cloud)) {
                        return@withContext Result.Conflict
                    }
                    repository.clearActiveGameCheckpoint()
                    preferences.edit().putString("player", playerId)
                        .putString("last_cloud_fingerprint", fingerprint(raw)).commit()
                    Result.Restored
                } finally {
                    await(client.discardAndClose(snapshot))
                }
            } catch (error: Exception) {
                Log.w(TAG, "Unable to restore selected cloud profile", error)
                reportCloudError("restore_chosen_failed", error)
                Result.Unavailable
            }
        }
    }

    // Publish content-addressed chunks first and the root manifest last. Interrupted
    // uploads leave the previous root intact. All calls run on the IO dispatcher.
    private fun writePayload(root: Snapshot, client: SnapshotsClient, raw: String): Boolean {
        val bytes = raw.toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_SAVE_BYTES)
        if (bytes.size <= CHUNK_BYTES) return root.snapshotContents.writeBytes(bytes)
        val compressed = ByteArrayOutputStream().use { buffer ->
            GZIPOutputStream(buffer).use { it.write(bytes) }
            buffer.toByteArray()
        }
        val count = (compressed.size + CHUNK_BYTES - 1) / CHUNK_BYTES
        require(count in 1..MAX_CHUNKS)
        val hash = payloadHash(compressed)
        for (i in 0 until count) {
            val name = "mp2_${hash}_$i"
            val opened = await(client.open(name, true))
            if (opened.isConflict) return false
            val chunk = opened.data ?: return false
            var committed = false
            try {
                val part = compressed.copyOfRange(i * CHUNK_BYTES, minOf((i + 1) * CHUNK_BYTES, compressed.size))
                val existing = chunk.snapshotContents.readFully()
                if (existing.contentEquals(part)) continue
                if (existing.isNotEmpty() || !chunk.snapshotContents.writeBytes(part)) return false
                await(client.commitAndClose(chunk, SnapshotMetadataChange.EMPTY_CHANGE))
                committed = true
            } finally {
                if (!committed) await(client.discardAndClose(chunk))
            }
        }
        return root.snapshotContents.writeBytes("MP2|$hash|$count".toByteArray(Charsets.UTF_8))
    }

    private fun readPayload(root: Snapshot, client: SnapshotsClient): ByteArray {
        val bytes = root.snapshotContents.readFully()
        if (bytes.size < 4 || !bytes.copyOfRange(0, 4).contentEquals("MP2|".toByteArray())) return bytes
        val parts = bytes.toString(Charsets.UTF_8).split('|')
        require(parts.size == 3 && parts[1].matches(Regex("[0-9a-f]{64}")))
        val count = parts[2].toInt()
        require(count in 1..MAX_CHUNKS)
        val compressed = ByteArrayOutputStream()
        for (i in 0 until count) {
            val opened = await(client.open("mp2_${parts[1]}_$i", false))
            require(!opened.isConflict)
            val chunk = opened.data ?: error("Missing cloud chunk")
            try {
                val part = chunk.snapshotContents.readFully()
                require(part.isNotEmpty() && part.size <= CHUNK_BYTES)
                compressed.write(part)
            } finally {
                await(client.discardAndClose(chunk))
            }
        }
        val packed = compressed.toByteArray()
        require(payloadHash(packed) == parts[1]) { "Cloud chunk checksum mismatch" }
        return GZIPInputStream(ByteArrayInputStream(packed)).use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                require(output.size().toLong() + read <= MAX_SAVE_BYTES)
                output.write(buffer, 0, read)
            }
            output.toByteArray()
        }
    }

    private fun payloadHash(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun <T> await(task: Task<T>): T = Tasks.await(task, 20, TimeUnit.SECONDS)

    private fun fingerprint(value: String): String = Base64.encodeToString(
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8)),
        Base64.NO_WRAP
    )

    private fun hasValidatedNetwork(): Boolean {
        val manager = activity.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun conflict(): Result = Result.Conflict

    enum class Result { Synced, Restored, RestoreAvailable, Offline, NotSignedIn, Conflict, Unavailable }
    enum class SyncState { IDLE, SYNCING, SYNCED, OFFLINE, NOT_SIGNED_IN, CONFLICT, RESTORE_AVAILABLE, UNAVAILABLE }

    companion object {
        private val syncMutex = Mutex()
        private const val TAG = "PlayGamesCloudSave"
        private const val SAVE_NAME = "monkeypop_profile_v1"
        // Bound JSON parsing and gzip expansion on mobile devices. Packed progress for
        // the supported level range stays below this limit; larger payloads are rejected.
        private const val MAX_SAVE_BYTES = 16 * 1024 * 1024
        private const val CHUNK_BYTES = 1024 * 1024
        private const val MAX_CHUNKS = 128
    }
}
