package com.ravlal.monkeypop

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import android.util.Log
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ravlal.monkeypop.services.cloud.CloudSyncBackoff
import com.ravlal.monkeypop.services.cloud.PlayGamesCloudSave
import com.ravlal.monkeypop.services.diagnostics.CrashReporter
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.games.PlayGames
import com.ravlal.monkeypop.data.repository.UserProfileRepository
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.shop.Item
import com.ravlal.monkeypop.game.level.MyLevelManager
import com.ravlal.monkeypop.services.ads.AdManager
import com.ravlal.monkeypop.services.ads.ConsentManager
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Event
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Parameter
import com.ravlal.monkeypop.services.sound.MySoundManager
import com.ravlal.monkeypop.services.timer.LivesTimer
import com.ravlal.monkeypop.services.notifications.SmartNotificationScheduler
import com.ravlal.monkeypop.services.update.AppUpdateUiState
import com.ravlal.monkeypop.services.update.InAppUpdateManager
import com.ravlal.monkeypop.services.update.ReleaseNotes
import com.ravlal.monkeypop.services.update.WhatsNewManager
import com.ravlal.monkeypop.ui.navigation.MonkeyPopNavHost
import com.ravlal.monkeypop.ui.theme.MonkeyPopTheme
import com.ravlal.ravlal_gameengine.ui.GameActivity

/**
 * Single-Activity Jetpack Compose host extending GameActivity for RavLal-GameEngine support.
 * Opens directly into MenuScreen (no in-app splash screen).
 */
class MainActivity : GameActivity() {

    internal data class CloudRestoreChoice(
        val local: UserProfileEntity,
        val cloud: UserProfileEntity
    )

    private val _cloudRestoreChoice = MutableStateFlow<CloudRestoreChoice?>(null)
    internal val cloudRestoreChoice = _cloudRestoreChoice.asStateFlow()

    internal enum class LauncherAction { PLAY_LEVEL, PROFILE, DAILY_LOGIN, DAILY_WHEEL }
    private val _launcherAction = MutableStateFlow<LauncherAction?>(null)
    internal val launcherAction = _launcherAction.asStateFlow()

    private fun acceptLauncherIntent(intent: Intent?) {
        _launcherAction.value = when (intent?.action) {
            ACTION_PLAY_LEVEL -> LauncherAction.PLAY_LEVEL
            ACTION_PROFILE -> LauncherAction.PROFILE
            ACTION_OPEN_DAILY_LOGIN -> LauncherAction.DAILY_LOGIN
            ACTION_OPEN_DAILY_WHEEL -> LauncherAction.DAILY_WHEEL
            else -> null
        }
    }

    internal fun consumeLauncherAction(action: LauncherAction): Boolean =
        _launcherAction.compareAndSet(action, null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        acceptLauncherIntent(intent)
    }

    private var cloudSave: PlayGamesCloudSave? = null
    private val cloudSyncWakeup = Channel<Unit>(Channel.CONFLATED)
    private val _playGamesSignInFailed = MutableStateFlow(false)
    internal val playGamesSignInFailed = _playGamesSignInFailed.asStateFlow()

    private lateinit var inAppUpdateManager: InAppUpdateManager
    private lateinit var whatsNewManager: WhatsNewManager
    private val _appUpdateState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    internal val appUpdateState = _appUpdateState.asStateFlow()
    private val _pendingWhatsNew = MutableStateFlow<ReleaseNotes?>(null)
    internal val pendingWhatsNew = _pendingWhatsNew.asStateFlow()
    @Volatile
    internal var pendingMilestoneLevel: Int = 0

    private val inAppUpdateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (::inAppUpdateManager.isInitialized) {
            inAppUpdateManager.onUpdateFlowResult(result.resultCode)
        }
    }

    internal fun startFlexibleAppUpdate() {
        if (::inAppUpdateManager.isInitialized) {
            inAppUpdateManager.startFlexibleUpdate(this)
        }
    }

    internal fun dismissAppUpdatePrompt() {
        if (::inAppUpdateManager.isInitialized) {
            inAppUpdateManager.dismissPrompt()
        }
    }

    internal fun completeAppUpdate() {
        if (::inAppUpdateManager.isInitialized) {
            inAppUpdateManager.completeUpdate()
        }
    }

    internal fun acknowledgeWhatsNew() {
        val notes = _pendingWhatsNew.value ?: return
        _pendingWhatsNew.value = null
        if (::whatsNewManager.isInitialized) {
            whatsNewManager.markSeen(notes.versionCode)
        }
    }

    private var signInFailureReported = false
    private var restorePromptShown = false
    private var conflictToastShown = false
    private val cloudPrefs by lazy {
        getSharedPreferences(CLOUD_SYNC_PREFS, MODE_PRIVATE)
    }
    val isDebugBuild: Boolean get() = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    val debugFeaturesEnabled: Boolean get() = isDebugBuild && !BuildConfig.RELEASE_LIKE_TEST

    internal fun requestCloudSync() {
        cloudSyncWakeup.trySend(Unit)
    }

    internal fun retryPlayGamesSignIn() {
        val saveClient = cloudSave ?: return
        AnalyticsTracker.log(Event.CLOUD_SIGN_IN_STARTED, mapOf(Parameter.SOURCE to "manual"))
        PlayGames.getGamesSignInClient(this).signIn()
            .addOnCompleteListener { task ->
                if (task.isSuccessful && task.result.isAuthenticated) {
                    AnalyticsTracker.log(Event.CLOUD_SIGN_IN_SUCCEEDED, mapOf(Parameter.SOURCE to "manual"))
                    _playGamesSignInFailed.value = false
                    restorePromptShown = false
                    conflictToastShown = false
                    lifecycleScope.launch {
                        val result = saveClient.sync()
                        // Log.d("PlayGamesCloudSave", "Post manual sign-in sync status: $result")
                        handleSyncResult(saveClient, result)
                    }
                } else {
                    AnalyticsTracker.log(
                        Event.CLOUD_SIGN_IN_FAILED,
                        mapOf(
                            Parameter.SOURCE to "manual",
                            Parameter.ERROR_CODE to (task.exception?.javaClass?.simpleName ?: "unauthenticated"),
                        )
                    )
                    _playGamesSignInFailed.value = true
                    Log.w("PlayGamesCloudSave", "Manual Play Games sign-in failed", task.exception)
                    CrashReporter.recordNonFatalMessage(
                        "play_games_signin_failed",
                        task.exception?.message ?: "manual_signin_unauthenticated"
                    )
                }
            }
    }

    internal suspend fun resetTestProgress(): PlayGamesCloudSave.Result {
        if (!debugFeaturesEnabled) return PlayGamesCloudSave.Result.Unavailable
        return cloudSave?.resetForTesting() ?: PlayGamesCloudSave.Result.Unavailable
    }

    private lateinit var audioManager: AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null
    internal var onGameplayInterruption: (() -> Unit)? = null
    private var activityResumed = false
    private var audioFocusGranted = false
    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                audioFocusGranted = true
                if (activityResumed) (soundManager as? MySoundManager)?.setAudioFocusAllowed(true)
            }
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                audioFocusGranted = false
                if (activityResumed && change != AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
                    onGameplayInterruption?.invoke()
                }
                (soundManager as? MySoundManager)?.setAudioFocusAllowed(false)
            }
        }
    }

    lateinit var userProfileRepository: UserProfileRepository
        private set
    lateinit var adManager: AdManager
        private set
    private var mobileAdsInitialized = false
    lateinit var livesTimer: LivesTimer
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            acceptLauncherIntent(intent)
            AnalyticsTracker.log(
                Event.APP_OPENED,
                mapOf(Parameter.SOURCE to (intent?.action ?: "launcher"))
            )
            AnalyticsTracker.log(Event.SESSION_STARTED)
        }
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        inAppUpdateManager = InAppUpdateManager(this).also { manager ->
            manager.attachLauncher(inAppUpdateLauncher)
            lifecycleScope.launch {
                manager.uiState.collect { _appUpdateState.value = it }
            }
        }
        whatsNewManager = WhatsNewManager(this)
        setTheme(R.style.Theme_MonkeyPop)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { it.remove() }
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        setContent {
            MonkeyPopTheme {
                val bgRes = if (com.ravlal.monkeypop.ui.components.rememberIsNight()) {
                    R.drawable.menu_home_night
                } else {
                    R.drawable.menu_home_day
                }
                androidx.compose.foundation.layout.Box(
                    modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    com.ravlal.monkeypop.ui.components.SampledImage(
                        drawableRes = bgRes,
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        useRgb565 = true,
                        modifier = androidx.compose.ui.Modifier.fillMaxSize()
                    )
                    androidx.compose.foundation.layout.Column(
                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                    ) {
                        androidx.compose.foundation.layout.Box(
                            contentAlignment = androidx.compose.ui.Alignment.Center
                        ) {
                            com.ravlal.monkeypop.ui.components.SampledImage(
                                drawableRes = R.drawable.light_bg,
                                contentDescription = null,
                                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                maxWidthPx = 600,
                                maxHeightPx = 600,
                                modifier = androidx.compose.ui.Modifier.size(280.dp)
                            )
                            com.ravlal.monkeypop.ui.components.SampledImage(
                                drawableRes = R.drawable.logo,
                                contentDescription = "Monkey Pop",
                                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                maxWidthPx = 900,
                                maxHeightPx = 450,
                                modifier = androidx.compose.ui.Modifier.fillMaxWidth(0.76f)
                            )
                        }
                        androidx.compose.foundation.layout.Spacer(
                            modifier = androidx.compose.ui.Modifier.height(16.dp)
                        )
                        androidx.compose.material3.CircularProgressIndicator(
                            color = androidx.compose.ui.graphics.Color(0xFFFFD54F),
                            trackColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.25f),
                            strokeWidth = 4.dp,
                            modifier = androidx.compose.ui.Modifier.size(34.dp)
                        )
                    }
                }
            }
        }
        lifecycleScope.launch {
            userProfileRepository = withContext(Dispatchers.IO) {
                UserProfileRepository.getInstance(applicationContext)
            }
            userProfileRepository.recoverInterruptedRecoveryPurchases()
            _pendingWhatsNew.value = whatsNewManager.resolvePendingNotes(userProfileRepository.snapshot)
            startGameServices(savedInstanceState)
            if (::inAppUpdateManager.isInitialized) {
                inAppUpdateManager.checkForUpdate()
            }
        }
    }

    private fun startGameServices(savedInstanceState: Bundle?) {
        // Debug-only test balance; never inject when a real Play Games project is configured.
        if (debugFeaturesEnabled && getString(R.string.game_services_project_id).isBlank()) {
            userProfileRepository.updateItemNum(Item.COIN, 100_000)
        }
        if (userProfileRepository.wasTampered) {
            com.ravlal.monkeypop.services.diagnostics.CrashReporter.setCustomKey("profile_tampered", true)
        }
        if (userProfileRepository.storageUnavailable) {
            com.ravlal.monkeypop.services.diagnostics.CrashReporter.setCustomKey("storage_unavailable", true)
            Toast.makeText(
                this,
                getString(R.string.txt_profile_unavailable_toast),
                Toast.LENGTH_LONG
            ).show()
        } else if (userProfileRepository.recoveredFromDatabaseFailure) {
            com.ravlal.monkeypop.services.diagnostics.CrashReporter.setCustomKey("profile_recreated", true)
            Toast.makeText(
                this,
                getString(R.string.txt_profile_recreated_toast),
                Toast.LENGTH_LONG
            ).show()
        }

        setLevelManager(MyLevelManager(this))
        val soundMgr = MySoundManager(this)
        if (soundMgr.musicState != userProfileRepository.isMusicEnabled) {
            soundMgr.switchMusicState()
        }
        if (soundMgr.soundState != userProfileRepository.isSoundEnabled) {
            soundMgr.switchSoundState()
        }
        setSoundManager(soundMgr)
        refreshAudioFocus()

        livesTimer = LivesTimer(this)

        adManager = AdManager(this)
        if (AdManager.ADS_ENABLED) {
            ConsentManager.gatherConsent(this) { canRequestAds ->
                if (canRequestAds && !isFinishing && !isDestroyed) {
                    initializeMobileAdsOnce()
                }
            }
        } else {
            ConsentManager.refresh(this)
        }

        if (savedInstanceState == null) {
            soundManager.loadMusic(R.raw.happy_and_joyful_children)
        }

        if (getString(R.string.game_services_project_id).isNotBlank()) {
            val cloudSave = PlayGamesCloudSave(this, userProfileRepository)
            this.cloudSave = cloudSave
            var signInRequested = cloudPrefs.getBoolean(KEY_AUTO_SIGNIN_ATTEMPTED, false)
            var consecutiveFailures = 0
            lifecycleScope.launch {
                repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (isActive) {
                        // Avoid background polling while actively playing a level; sync resumes on exit or explicit trigger.
                        if (onGameplayInterruption != null && consecutiveFailures == 0) {
                            withTimeoutOrNull(CloudSyncBackoff.BASE_INTERVAL_MS) {
                                cloudSyncWakeup.receive()
                            }
                            continue
                        }
                        val syncResult = cloudSave.sync()
                        // Log.d("PlayGamesCloudSave", "Sync status: $syncResult")
                        val succeeded = syncResult == PlayGamesCloudSave.Result.Synced ||
                            syncResult == PlayGamesCloudSave.Result.Restored ||
                            syncResult == PlayGamesCloudSave.Result.RestoreAvailable
                        if (succeeded) {
                            _playGamesSignInFailed.value = false
                        }
                        consecutiveFailures = if (succeeded) 0 else (consecutiveFailures + 1).coerceAtMost(10)
                        when (syncResult) {
                            PlayGamesCloudSave.Result.NotSignedIn -> {
                                if (!signInRequested) {
                                    signInRequested = true
                                    cloudPrefs.edit().putBoolean(KEY_AUTO_SIGNIN_ATTEMPTED, true).apply()
                                    AnalyticsTracker.log(Event.CLOUD_SIGN_IN_STARTED, mapOf(Parameter.SOURCE to "auto"))
                                    PlayGames.getGamesSignInClient(this@MainActivity).signIn()
                                        .addOnCompleteListener { task ->
                                            if (task.isSuccessful) {
                                                // Log.d("PlayGamesCloudSave", "Sign-in authenticated: ${task.result.isAuthenticated}")
                                                _playGamesSignInFailed.value = !task.result.isAuthenticated
                                                if (task.result.isAuthenticated) {
                                                    AnalyticsTracker.log(Event.CLOUD_SIGN_IN_SUCCEEDED, mapOf(Parameter.SOURCE to "auto"))
                                                    lifecycleScope.launch {
                                                        val result = cloudSave.sync()
                                                        // Log.d("PlayGamesCloudSave", "Post auto sign-in sync status: $result")
                                                        handleSyncResult(cloudSave, result)
                                                        requestCloudSync()
                                                    }
                                                } else {
                                                    AnalyticsTracker.log(
                                                        Event.CLOUD_SIGN_IN_FAILED,
                                                        mapOf(
                                                            Parameter.SOURCE to "auto",
                                                            Parameter.ERROR_CODE to "unauthenticated",
                                                        )
                                                    )
                                                }
                                            } else {
                                                AnalyticsTracker.log(
                                                    Event.CLOUD_SIGN_IN_FAILED,
                                                    mapOf(
                                                        Parameter.SOURCE to "auto",
                                                        Parameter.ERROR_CODE to (task.exception?.javaClass?.simpleName ?: "exception"),
                                                    )
                                                )
                                                _playGamesSignInFailed.value = true
                                                Log.w("PlayGamesCloudSave", "Play Games sign-in failed", task.exception)
                                                if (!signInFailureReported) {
                                                    signInFailureReported = true
                                                    CrashReporter.recordNonFatalMessage(
                                                        "play_games_signin_failed",
                                                        task.exception?.message ?: "auto_signin_failed"
                                                    )
                                                }
                                            }
                                        }
                                } else {
                                    _playGamesSignInFailed.value = true
                                }
                            }
                            else -> handleSyncResult(cloudSave, syncResult)
                        }
                        val nextDelay = CloudSyncBackoff.nextDelayMs(succeeded, consecutiveFailures)
                        withTimeoutOrNull(nextDelay) {
                            cloudSyncWakeup.receive()
                        }
                    }
                }
            }
        }

        setContent {
            MonkeyPopTheme {
                MonkeyPopNavHost(mainActivity = this)
            }
        }
    }

    internal fun initializeAdsAfterConsent() = initializeMobileAdsOnce()

    private fun initializeMobileAdsOnce() {
        if (mobileAdsInitialized || !AdManager.ADS_ENABLED) return
        mobileAdsInitialized = true
        MobileAds.initialize(this) {
            runOnUiThread {
                if (!isFinishing && !isDestroyed) adManager.onMobileAdsInitialized()
            }
        }
    }

    private suspend fun handleSyncResult(
        cloudSave: PlayGamesCloudSave,
        syncResult: PlayGamesCloudSave.Result
    ) {
        when (syncResult) {
            PlayGamesCloudSave.Result.Synced -> {
                _playGamesSignInFailed.value = false
            }
            PlayGamesCloudSave.Result.Restored -> {
                _playGamesSignInFailed.value = false
                val manager = soundManager as? MySoundManager
                if (manager != null) {
                    if (manager.musicState != userProfileRepository.isMusicEnabled) manager.switchMusicState()
                    if (manager.soundState != userProfileRepository.isSoundEnabled) manager.switchSoundState()
                }
                refreshAudioFocus()
                Toast.makeText(
                    this,
                    getString(R.string.txt_cloud_progress_restored),
                    Toast.LENGTH_SHORT
                ).show()
            }
            PlayGamesCloudSave.Result.RestoreAvailable -> {
                _playGamesSignInFailed.value = false
                offerCloudRestore(cloudSave)
            }
            PlayGamesCloudSave.Result.Conflict -> {
                val cloud = cloudSave.readCloudProfile()
                if (cloud == null) {
                    if (!conflictToastShown) {
                        conflictToastShown = true
                        Toast.makeText(
                            this,
                            getString(R.string.txt_cloud_conflict_safe),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else if (!restorePromptShown) {
                    showCloudRestorePrompt(cloud)
                }
            }
            else -> Unit
        }
    }

    private suspend fun offerCloudRestore(cloudSave: PlayGamesCloudSave) {
        if (restorePromptShown) return
        restorePromptShown = true
        val cloud = cloudSave.readCloudProfile()
        if (cloud == null) {
            restorePromptShown = false
            Log.w("PlayGamesCloudSave", "Cloud save changed before restore preview")
            CrashReporter.recordNonFatalMessage("cloud_restore_stale", "Cloud snapshot changed before restore preview")
            Toast.makeText(
                this,
                getString(R.string.txt_cloud_restore_stale_toast),
                Toast.LENGTH_LONG
            ).show()
            return
        }
        showCloudRestorePrompt(cloud)
    }

    private fun showCloudRestorePrompt(cloud: UserProfileEntity) {
        restorePromptShown = true
        AnalyticsTracker.log(
            Event.CLOUD_RESTORE_PROMPTED,
            mapOf(
                Parameter.LEVEL to cloud.currentLevel,
                Parameter.STARS to cloud.totalStars,
            )
        )
        _cloudRestoreChoice.value = CloudRestoreChoice(userProfileRepository.snapshot, cloud)
    }

    internal fun dismissCloudRestorePrompt() {
        AnalyticsTracker.log(Event.CLOUD_RESTORE_DECLINED)
        _cloudRestoreChoice.value = null
    }

    internal fun loadCloudRestorePrompt() {
        val choice = _cloudRestoreChoice.value ?: return
        _cloudRestoreChoice.value = null
        val saveClient = this.cloudSave ?: return
        lifecycleScope.launch {
            val result = saveClient.restoreChosenCloud(choice.local, choice.cloud)
            AnalyticsTracker.log(
                Event.CLOUD_RESTORE_COMPLETED,
                mapOf(
                    Parameter.SYNC_RESULT to result.name.lowercase(),
                    Parameter.LEVEL to choice.cloud.currentLevel,
                )
            )
            val message = if (result == PlayGamesCloudSave.Result.Restored) {
                val manager = soundManager as? MySoundManager
                if (manager != null) {
                    if (manager.musicState != userProfileRepository.isMusicEnabled) manager.switchMusicState()
                    if (manager.soundState != userProfileRepository.isSoundEnabled) manager.switchSoundState()
                }
                refreshAudioFocus()
                requestCloudSync()
                getString(R.string.txt_cloud_progress_restored)
            } else {
                restorePromptShown = false
                CrashReporter.recordNonFatalMessage(
                    "cloud_restore_failed",
                    "result=$result,localLvl=${choice.local.currentLevel},cloudLvl=${choice.cloud.currentLevel}"
                )
                getString(R.string.txt_cloud_restore_failed)
            }
            Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
        }
    }

    override fun onStop() {
        val shouldSyncReminders = !isChangingConfigurations
        if (shouldSyncReminders) {
            AnalyticsTracker.log(Event.APP_BACKGROUNDED)
        }
        if (::userProfileRepository.isInitialized) {
            val appContext = applicationContext
            val repo = userProfileRepository
            lifecycleScope.launch(Dispatchers.IO) {
                if (shouldSyncReminders) {
                    SmartNotificationScheduler.syncAndSchedule(appContext, repo)
                }
                repo.flushPendingWrites()
            }
        }
        super.onStop()
    }

    override fun onResume() {
        activityResumed = true
        com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.refresh(this)
        SmartNotificationScheduler.onAppOpened(this)
        refreshAudioFocus()
        super.onResume()
        if (!audioFocusGranted) {
            (soundManager as? MySoundManager)?.setAudioFocusAllowed(false)
        }
        if (AdManager.ADS_ENABLED && ::adManager.isInitialized) {
            ConsentManager.retryConsentIfNeeded(this) {
                if (!isFinishing && !isDestroyed) initializeMobileAdsOnce()
            }
        }
        if (::inAppUpdateManager.isInitialized) {
            inAppUpdateManager.checkForUpdate()
        }
    }

    override fun onPause() {
        activityResumed = false
        (soundManager as? MySoundManager)?.setAudioFocusAllowed(false)
        if (::audioManager.isInitialized) abandonGameAudioFocus()
        super.onPause()
    }

    override fun onDestroy() {
        if (::inAppUpdateManager.isInitialized) inAppUpdateManager.release()
        if (::adManager.isInitialized) adManager.destroy()
        super.onDestroy()
    }

    internal fun refreshAudioFocus() {
        if (!::audioManager.isInitialized) return
        val manager = soundManager as? MySoundManager ?: return
        val wantsAudio = manager.musicState || manager.soundState
        if (!wantsAudio) {
            abandonGameAudioFocus()
            manager.setAudioFocusAllowed(false)
            return
        }
        if (activityResumed && !audioFocusGranted) {
            requestGameAudioFocus()
        }
    }

    private fun requestGameAudioFocus() {
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(audioFocusListener)
                .build()
            audioFocusRequest = request
            audioManager.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                audioFocusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
        audioFocusGranted = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        (soundManager as? MySoundManager)?.setAudioFocusAllowed(audioFocusGranted)
    }

    private fun abandonGameAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let(audioManager::abandonAudioFocusRequest)
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(audioFocusListener)
        }
        audioFocusGranted = false
    }

    companion object {
        const val ACTION_PLAY_LEVEL = "com.ravlal.monkeypop.PLAY_LEVEL"
        const val ACTION_PROFILE = "com.ravlal.monkeypop.PROFILE"
        const val ACTION_OPEN_DAILY_LOGIN = "com.ravlal.monkeypop.DAILY_LOGIN"
        const val ACTION_OPEN_DAILY_WHEEL = "com.ravlal.monkeypop.DAILY_WHEEL"
        private const val CLOUD_SYNC_PREFS = "play_games_cloud_sync"
        private const val KEY_AUTO_SIGNIN_ATTEMPTED = "auto_signin_attempted"
    }
}
