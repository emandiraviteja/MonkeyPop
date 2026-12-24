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
import com.google.android.gms.tasks.Tasks
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.repository.UserProfileRepository
import kotlinx.coroutines.Dispatchers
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
    private var conflictReported = false

    suspend fun sync(): Result = syncMutex.withLock { withContext(Dispatchers.IO) {
        if (!hasValidatedNetwork()) return@withContext Result.Offline
        try {
            val authenticated = await(PlayGames.getGamesSignInClient(activity).isAuthenticated)
            if (!authenticated.isAuthenticated) return@withContext Result.NotSignedIn
            val playerId = await(PlayGames.getPlayersClient(activity).currentPlayerId)
            val previousPlayer = preferences.getString("player", null)
            if (previousPlayer != null && previousPlayer != playerId) return@withContext conflict()

            val client = PlayGames.getSnapshotsClient(activity)
            val opened = await(client.open(SAVE_NAME, true))
            if (opened.isConflict) return@withContext conflict()
            val snapshot = opened.data ?: return@withContext Result.Unavailable
            var closed = false
            try {
                val bytes = snapshot.snapshotContents.readFully()
                require(bytes.size <= MAX_SAVE_BYTES) { "Cloud save is too large" }
                val remote = bytes.toString(Charsets.UTF_8)
                val local = repository.snapshot
                val localData = CloudProfileCodec.encode(local)
                val previousData = preferences.getString("last_cloud_fingerprint", null)
                val remoteFingerprint = fingerprint(remote)
                val localFingerprint = fingerprint(localData)

                if (remote.isNotEmpty()) {
                    // Refuse to overwrite unknown formats or incompatible future versions.
                    val remoteProfile = CloudProfileCodec.decode(remote)
                    if ((previousData == null && isFresh(local)) ||
                        (previousData != null && localFingerprint == previousData && remoteFingerprint != previousData)) {
                        if (!repository.restoreCloudProfileDurably(local, remoteProfile)) return@withContext conflict()
                        preferences.edit().putString("player", playerId)
                            .putString("last_cloud_fingerprint", remoteFingerprint).commit()
                        return@withContext Result.Restored
                    }
                    if (previousData == null && remote != localData) return@withContext conflict()
                    if (previousData != null && remoteFingerprint != previousData && remote != localData) {
                        // Both devices may have spent coins. Don't guess which balance is correct.
                        return@withContext conflict()
                    }
                } else if (previousData != null && previousData.isNotEmpty()) {
                    return@withContext conflict()
                }

                if (remote == localData) {
                    preferences.edit().putString("player", playerId)
                        .putString("last_cloud_fingerprint", remoteFingerprint).commit()
                    return@withContext Result.Synced
                }

                // A sign-in switch while the snapshot was open must not copy profiles across accounts.
                if (await(PlayGames.getPlayersClient(activity).currentPlayerId) != playerId) {
                    return@withContext conflict()
                }
                if (!snapshot.snapshotContents.writeBytes(localData.toByteArray(Charsets.UTF_8))) {
                    return@withContext Result.Unavailable
                }
                await(client.commitAndClose(snapshot, SnapshotMetadataChange.EMPTY_CHANGE))
                closed = true
                preferences.edit().putString("player", playerId)
                    .putString("last_cloud_fingerprint", localFingerprint).commit()
                Result.Synced
            } finally {
                if (!closed) {
                    try { await(client.discardAndClose(snapshot)) }
                    catch (error: Exception) { Log.w(TAG, "Could not close cloud snapshot", error) }
                }
            }
        } catch (error: Exception) {
            Log.w(TAG, "Cloud sync unavailable", error)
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
                    val oldData = snapshot.snapshotContents.readFully()
                    require(oldData.size <= MAX_SAVE_BYTES)
                    if (oldData.isNotEmpty()) CloudProfileCodec.decode(oldData.toString(Charsets.UTF_8))
                    if (repository.snapshot != expectedLocal ||
                        await(PlayGames.getPlayersClient(activity).currentPlayerId) != playerId) {
                        return@withContext Result.Conflict
                    }
                    if (!snapshot.snapshotContents.writeBytes(data.toByteArray(Charsets.UTF_8))) {
                        return@withContext Result.Unavailable
                    }
                    await(client.commitAndClose(snapshot, SnapshotMetadataChange.EMPTY_CHANGE))
                    closed = true
                    if (!repository.restoreCloudProfileDurably(expectedLocal, fresh)) return@withContext Result.Conflict
                    preferences.edit().putString("player", playerId)
                        .putString("last_cloud_fingerprint", fingerprint(data)).commit()
                    conflictReported = false
                    Result.Restored
                } finally {
                    if (!closed) {
                        try { await(client.discardAndClose(snapshot)) }
                        catch (error: Exception) { Log.w(TAG, "Could not close reset snapshot", error) }
                    }
                }
            } catch (error: Exception) {
                Log.w(TAG, "Test reset unavailable", error)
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
                val client = PlayGames.getSnapshotsClient(activity)
                val opened = await(client.open(SAVE_NAME, false))
                if (opened.isConflict) return@withContext null
                val snapshot = opened.data ?: return@withContext null
                try {
                    val bytes = snapshot.snapshotContents.readFully()
                    require(bytes.isNotEmpty() && bytes.size <= MAX_SAVE_BYTES)
                    CloudProfileCodec.decode(bytes.toString(Charsets.UTF_8))
                } finally {
                    await(client.discardAndClose(snapshot))
                }
            } catch (error: Exception) {
                Log.w(TAG, "Unable to inspect cloud profile", error)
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
                val client = PlayGames.getSnapshotsClient(activity)
                val opened = await(client.open(SAVE_NAME, false))
                if (opened.isConflict) return@withContext Result.Conflict
                val snapshot = opened.data ?: return@withContext Result.Unavailable
                try {
                    val bytes = snapshot.snapshotContents.readFully()
                    require(bytes.isNotEmpty() && bytes.size <= MAX_SAVE_BYTES)
                    val raw = bytes.toString(Charsets.UTF_8)
                    val cloud = CloudProfileCodec.decode(raw)
                    if (cloud != expectedCloud ||
                        await(PlayGames.getPlayersClient(activity).currentPlayerId) != playerId ||
                        !repository.restoreCloudProfileDurably(expectedLocal, cloud)) {
                        return@withContext Result.Conflict
                    }
                    preferences.edit().putString("player", playerId)
                        .putString("last_cloud_fingerprint", fingerprint(raw)).commit()
                    Result.Restored
                } finally {
                    await(client.discardAndClose(snapshot))
                }
            } catch (error: Exception) {
                Log.w(TAG, "Unable to restore selected cloud profile", error)
                Result.Unavailable
            }
        }
    }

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

    private fun isFresh(p: UserProfileEntity): Boolean =
        !p.profileNameSet && p.currentLevel == 1 && p.coins == UserProfileEntity.INITIAL_COINS &&
            p.colorBalls == UserProfileEntity.STARTING_COLOR_BALLS &&
            p.fireballs == UserProfileEntity.STARTING_FIREBALLS &&
            p.bombs == UserProfileEntity.STARTING_BOMBS && p.levelStarsJson == "{}" &&
            p.highScoresJson == "{}" && p.seenTutorialsJson == "[]" && p.wheelLastSpinTime == 0L

    private fun conflict(): Result {
        if (conflictReported) return Result.Unavailable
        conflictReported = true
        return Result.Conflict
    }

    enum class Result { Synced, Restored, Offline, NotSignedIn, Conflict, Unavailable }

    companion object {
        private val syncMutex = Mutex()
        private const val TAG = "PlayGamesCloudSave"
        private const val SAVE_NAME = "monkeypop_profile_v1"
        private const val MAX_SAVE_BYTES = 3 * 1024 * 1024
    }
}
