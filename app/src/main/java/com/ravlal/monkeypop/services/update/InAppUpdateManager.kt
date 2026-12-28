package com.ravlal.monkeypop.services.update

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.core.content.edit
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallState
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** UI states exposed by [InAppUpdateManager] to Compose overlays. */
sealed interface AppUpdateUiState {
    /** No update action needed right now. */
    data object Idle : AppUpdateUiState

    /** Play Store reports a newer [availableVersionCode] is ready to download. */
    data class UpdateAvailable(val availableVersionCode: Int) : AppUpdateUiState

    /** Flexible update is downloading in the background; [progress] is 0f..1f (or null if unknown). */
    data class Downloading(val progress: Float?) : AppUpdateUiState

    /** Update finished downloading and is ready for the player to restart and install. */
    data class ReadyToRestart(val availableVersionCode: Int? = null) : AppUpdateUiState
}

/** Pure cooldown / gating rules for Play In-App Update prompts (easy to unit test). */
internal object UpdatePromptPolicy {
    const val DISMISS_COOLDOWN_MS = 24L * 60L * 60L * 1000L

    fun shouldPromptForUpdate(
        availableVersionCode: Int,
        dismissedVersionCode: Int,
        dismissedAtMs: Long,
        nowMs: Long,
        dismissedThisSession: Boolean
    ): Boolean {
        if (availableVersionCode <= 0) return false
        if (dismissedThisSession && dismissedVersionCode == availableVersionCode) return false
        if (dismissedVersionCode == availableVersionCode && dismissedAtMs > 0L) {
            val elapsed = nowMs - dismissedAtMs
            if (elapsed in 0L until DISMISS_COOLDOWN_MS) return false
        }
        return true
    }

    fun shouldPromptRestart(dismissedRestartThisSession: Boolean): Boolean =
        !dismissedRestartThisSession

    fun downloadProgress(bytesDownloaded: Long, totalBytesToDownload: Long): Float? {
        if (totalBytesToDownload <= 0L || bytesDownloaded < 0L) return null
        return (bytesDownloaded.toFloat() / totalBytesToDownload.toFloat()).coerceIn(0f, 1f)
    }

    /**
     * Play In-App Updates exposes only [targetVersionCode] (not the remote versionName).
     * When [currentVersionName] follows the `.<versionCode>` convention (e.g. `1.0.0.13` with
     * code `13`), swap the trailing segment to match (`v1.0.0.14`). Otherwise fall back safely
     * to `v<targetVersionCode>`.
     */
    fun formatTargetVersionLabel(
        currentVersionName: String,
        currentVersionCode: Int,
        targetVersionCode: Int
    ): String {
        val clean = currentVersionName.trim().removePrefix("v").removePrefix("V")
        val suffix = ".$currentVersionCode"
        return if (currentVersionCode > 0 && clean.endsWith(suffix)) {
            "v${clean.dropLast(suffix.length)}.$targetVersionCode"
        } else {
            "v$targetVersionCode"
        }
    }
}

/**
 * Play Store-only Flexible In-App Update coordinator (zero Remote Config / backend required).
 *
 * - Queries Google Play Store on app open (`onStart` / `onResume`).
 * - Shows a friendly custom MonkeyPop prompt before invoking Play's Flexible flow.
 * - Tracks background download progress via a slim non-blocking banner.
 * - Prompts to restart once downloaded (even if completed while backgrounded).
 * - Fails silently when offline, sideloaded via ADB, or when Play Store is unavailable.
 */
class InAppUpdateManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val playManager: AppUpdateManager = AppUpdateManagerFactory.create(appContext)

    private val _uiState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

    private var cachedUpdateInfo: AppUpdateInfo? = null
    private var cachedAvailableVersionCode: Int? = null
    private var updateLauncher: ActivityResultLauncher<IntentSenderRequest>? = null
    private var listenerRegistered = false
    private var dismissedVersionThisSession: Int = 0
    private var dismissedRestartThisSession: Boolean = false
    private var checkInFlight = false

    private val installStateListener = InstallStateUpdatedListener { state ->
        handleInstallState(state)
    }

    /** Attaches the ActivityResultLauncher used to start Google Play's update sheet. */
    fun attachLauncher(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        updateLauncher = launcher
        if (!listenerRegistered) {
            runCatching {
                playManager.registerListener(installStateListener)
                listenerRegistered = true
            }.onFailure { error ->
                Log.d(TAG, "registerListener skipped: ${error.message}")
            }
        }
    }

    /**
     * Queries Play Store quietly for available Flexible updates or already-downloaded updates.
     * Safe to call repeatedly on `onResume()` — ignores overlapping calls and errors.
     */
    fun checkForUpdate() {
        if (checkInFlight) return
        // Don't interrupt an active download banner with a redundant re-check.
        if (_uiState.value is AppUpdateUiState.Downloading) return

        checkInFlight = true
        runCatching {
            playManager.appUpdateInfo
                .addOnSuccessListener { info ->
                    checkInFlight = false
                    handleAppUpdateInfo(info)
                }
                .addOnFailureListener { error ->
                    checkInFlight = false
                    Log.d(TAG, "appUpdateInfo unavailable: ${error.javaClass.simpleName}")
                }
        }.onFailure { error ->
            checkInFlight = false
            Log.d(TAG, "appUpdateInfo call failed: ${error.message}")
        }
    }

    /** Launches Google Play's official Flexible download flow after player taps "Update Now". */
    fun startFlexibleUpdate(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        val info = cachedUpdateInfo
        val launcher = updateLauncher
        if (info == null || launcher == null) {
            _uiState.value = AppUpdateUiState.Idle
            return
        }
        val options = AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build()
        runCatching {
            val started = playManager.startUpdateFlowForResult(info, launcher, options)
            if (!started) {
                Log.d(TAG, "startUpdateFlowForResult returned false")
                _uiState.value = AppUpdateUiState.Idle
            }
        }.onFailure { error ->
            Log.d(TAG, "startUpdateFlowForResult failed: ${error.message}")
            _uiState.value = AppUpdateUiState.Idle
        }
    }

    /** Called from the Activity result callback if the player cancels/backs out of Play's sheet. */
    fun onUpdateFlowResult(resultCode: Int) {
        if (resultCode != Activity.RESULT_OK) {
            val current = _uiState.value
            if (current is AppUpdateUiState.UpdateAvailable) {
                dismissPrompt()
            } else {
                _uiState.value = AppUpdateUiState.Idle
            }
        }
    }

    /** Dismisses the currently displayed prompt without blocking gameplay. */
    fun dismissPrompt() {
        when (val state = _uiState.value) {
            is AppUpdateUiState.UpdateAvailable -> {
                dismissedVersionThisSession = state.availableVersionCode
                prefs.edit {
                    putInt(KEY_DISMISSED_VERSION, state.availableVersionCode)
                    putLong(KEY_DISMISSED_AT_MS, System.currentTimeMillis())
                }
                _uiState.value = AppUpdateUiState.Idle
            }
            is AppUpdateUiState.ReadyToRestart -> {
                dismissedRestartThisSession = true
                _uiState.value = AppUpdateUiState.Idle
            }
            else -> Unit
        }
    }

    /** Completes a downloaded Flexible update by restarting the app into the new version. */
    fun completeUpdate() {
        runCatching {
            playManager.completeUpdate()
        }.onFailure { error ->
            Log.d(TAG, "completeUpdate failed: ${error.message}")
            _uiState.value = AppUpdateUiState.Idle
        }
    }

    /** Releases Play Core listener references when the host Activity is destroyed. */
    fun release() {
        if (listenerRegistered) {
            runCatching { playManager.unregisterListener(installStateListener) }
            listenerRegistered = false
        }
        updateLauncher = null
        cachedUpdateInfo = null
        cachedAvailableVersionCode = null
    }

    private fun handleAppUpdateInfo(info: AppUpdateInfo) {
        val reportedVersion = info.availableVersionCode().takeIf { it > 0 }
        if (reportedVersion != null) {
            cachedAvailableVersionCode = reportedVersion
        }

        // Priority 1: update already downloaded (e.g. finished in background) -> prompt restart.
        if (info.installStatus() == InstallStatus.DOWNLOADED) {
            if (UpdatePromptPolicy.shouldPromptRestart(dismissedRestartThisSession)) {
                _uiState.value = AppUpdateUiState.ReadyToRestart(
                    availableVersionCode = reportedVersion ?: cachedAvailableVersionCode
                )
            }
            return
        }

        // Priority 2: download currently active -> keep progress banner visible.
        if (info.installStatus() == InstallStatus.DOWNLOADING ||
            info.installStatus() == InstallStatus.PENDING
        ) {
            val pct = UpdatePromptPolicy.downloadProgress(
                bytesDownloaded = info.bytesDownloaded(),
                totalBytesToDownload = info.totalBytesToDownload()
            )
            _uiState.value = AppUpdateUiState.Downloading(pct)
            return
        }

        // Priority 3: newer Flexible update available on Play Store -> respect cooldown.
        if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
            info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
        ) {
            cachedUpdateInfo = info
            val availableVersion = info.availableVersionCode()
            val dismissedVersion = prefs.getInt(KEY_DISMISSED_VERSION, 0)
            val dismissedAtMs = prefs.getLong(KEY_DISMISSED_AT_MS, 0L)
            val shouldShow = UpdatePromptPolicy.shouldPromptForUpdate(
                availableVersionCode = availableVersion,
                dismissedVersionCode = dismissedVersion,
                dismissedAtMs = dismissedAtMs,
                nowMs = System.currentTimeMillis(),
                dismissedThisSession = dismissedVersionThisSession == availableVersion
            )
            if (shouldShow) {
                _uiState.value = AppUpdateUiState.UpdateAvailable(availableVersion)
            }
        }
    }

    private fun handleInstallState(state: InstallState) {
        when (state.installStatus()) {
            InstallStatus.PENDING -> {
                _uiState.value = AppUpdateUiState.Downloading(null)
            }
            InstallStatus.DOWNLOADING -> {
                val pct = UpdatePromptPolicy.downloadProgress(
                    bytesDownloaded = state.bytesDownloaded(),
                    totalBytesToDownload = state.totalBytesToDownload()
                )
                _uiState.value = AppUpdateUiState.Downloading(pct)
            }
            InstallStatus.DOWNLOADED -> {
                dismissedRestartThisSession = false
                _uiState.value = AppUpdateUiState.ReadyToRestart(
                    availableVersionCode = cachedAvailableVersionCode
                )
            }
            InstallStatus.INSTALLED,
            InstallStatus.FAILED,
            InstallStatus.CANCELED -> {
                if (_uiState.value !is AppUpdateUiState.Idle) {
                    _uiState.value = AppUpdateUiState.Idle
                }
            }
            else -> Unit
        }
    }

    companion object {
        private const val TAG = "InAppUpdateManager"
        private const val PREFS_NAME = "monkeypop_app_update_prefs"
        private const val KEY_DISMISSED_VERSION = "dismissed_update_version_code"
        private const val KEY_DISMISSED_AT_MS = "dismissed_update_at_ms"
    }
}
