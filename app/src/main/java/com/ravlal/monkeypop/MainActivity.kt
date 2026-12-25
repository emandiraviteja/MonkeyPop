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
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ravlal.monkeypop.services.cloud.PlayGamesCloudSave
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
import com.ravlal.monkeypop.services.sound.MySoundManager
import com.ravlal.monkeypop.services.timer.LivesTimer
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

    internal enum class LauncherAction { PLAY_LEVEL, PROFILE }
    private val _launcherAction = MutableStateFlow<LauncherAction?>(null)
    internal val launcherAction = _launcherAction.asStateFlow()

    private fun acceptLauncherIntent(intent: Intent?) {
        _launcherAction.value = when (intent?.action) {
            "com.ravlal.monkeypop.PLAY_LEVEL" -> LauncherAction.PLAY_LEVEL
            "com.ravlal.monkeypop.PROFILE" -> LauncherAction.PROFILE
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
    private var restorePromptShown = false
    val isDebugBuild: Boolean get() = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    internal suspend fun resetTestProgress(): PlayGamesCloudSave.Result {
        if (!isDebugBuild) return PlayGamesCloudSave.Result.Unavailable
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
    lateinit var livesTimer: LivesTimer
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) acceptLauncherIntent(intent)
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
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
                androidx.compose.foundation.layout.Box(
                    modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) { androidx.compose.material3.CircularProgressIndicator() }
            }
        }
        lifecycleScope.launch {
            userProfileRepository = withContext(Dispatchers.IO) {
                UserProfileRepository.getInstance(applicationContext)
            }
            userProfileRepository.recoverInterruptedRecoveryPurchases()
            startGameServices(savedInstanceState)
        }
    }

    private fun startGameServices(savedInstanceState: Bundle?) {
        // Debug-only test balance; never inject when a real Play Games project is configured.
        if (isDebugBuild && getString(R.string.game_services_project_id).isBlank()) {
            userProfileRepository.updateItemNum(Item.COIN, 100_000)
        }
        if (userProfileRepository.recoveredFromDatabaseFailure) {
            Toast.makeText(
                this,
                "Saved profile storage could not be opened. A new profile was created.",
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

        livesTimer = LivesTimer(this)

        if (AdManager.ADS_ENABLED) MobileAds.initialize(this) {}
        adManager = AdManager(this)

        if (savedInstanceState == null) {
            soundManager.loadMusic(R.raw.happy_and_joyful_children)
        }

        if (getString(R.string.game_services_project_id).isNotBlank()) {
            val cloudSave = PlayGamesCloudSave(this, userProfileRepository)
            this.cloudSave = cloudSave
            var signInRequested = false
            lifecycleScope.launch {
                repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (isActive) {
                        val syncResult = cloudSave.sync()
                        Log.d("PlayGamesCloudSave", "Sync status: $syncResult")
                        when (syncResult) {
                            PlayGamesCloudSave.Result.Restored -> {
                                val manager = soundManager as? MySoundManager
                                if (manager != null) {
                                    if (manager.musicState != userProfileRepository.isMusicEnabled) manager.switchMusicState()
                                    if (manager.soundState != userProfileRepository.isSoundEnabled) manager.switchSoundState()
                                }
                                Toast.makeText(this@MainActivity, "Game progress restored", Toast.LENGTH_SHORT).show()
                            }
                            PlayGamesCloudSave.Result.RestoreAvailable -> {
                                offerCloudRestore(cloudSave)
                            }
                            PlayGamesCloudSave.Result.NotSignedIn -> {
                                if (!signInRequested) {
                                    signInRequested = true
                                    PlayGames.getGamesSignInClient(this@MainActivity).signIn()
                                        .addOnCompleteListener { task ->
                                            if (task.isSuccessful) {
                                                Log.d("PlayGamesCloudSave", "Sign-in authenticated: ${task.result.isAuthenticated}")
                                                if (task.result.isAuthenticated) lifecycleScope.launch {
                                                    if (cloudSave.sync() == PlayGamesCloudSave.Result.RestoreAvailable) {
                                                        offerCloudRestore(cloudSave)
                                                    }
                                                }
                                            } else {
                                                Log.w("PlayGamesCloudSave", "Play Games sign-in failed", task.exception)
                                            }
                                        }
                                }
                            }
                            PlayGamesCloudSave.Result.Conflict -> {
                                val cloud = cloudSave.readCloudProfile()
                                if (cloud == null) {
                                    Toast.makeText(this@MainActivity,
                                        "Cloud save conflict. Your device progress is safe.",
                                        Toast.LENGTH_LONG).show()
                                } else if (!restorePromptShown) {
                                    restorePromptShown = true
                                    showCloudRestorePrompt(cloud)
                                }
                            }
                            else -> Unit
                        }
                        delay(60_000)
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

    private suspend fun offerCloudRestore(cloudSave: PlayGamesCloudSave) {
        if (restorePromptShown) return
        restorePromptShown = true
        val cloud = cloudSave.readCloudProfile()
        if (cloud == null) {
            restorePromptShown = false
            Log.w("PlayGamesCloudSave", "Cloud save changed before restore preview")
            return
        }
                                    showCloudRestorePrompt(cloud)
    }

    private fun showCloudRestorePrompt(cloud: UserProfileEntity) {
        restorePromptShown = true
        _cloudRestoreChoice.value = CloudRestoreChoice(userProfileRepository.snapshot, cloud)
    }

    internal fun dismissCloudRestorePrompt() {
        _cloudRestoreChoice.value = null
    }

    internal fun loadCloudRestorePrompt() {
        val choice = _cloudRestoreChoice.value ?: return
        _cloudRestoreChoice.value = null
        val saveClient = this.cloudSave ?: return
        lifecycleScope.launch {
            val result = saveClient.restoreChosenCloud(choice.local, choice.cloud)
            val message = if (result == PlayGamesCloudSave.Result.Restored) {
                val manager = soundManager as? MySoundManager
                if (manager != null) {
                    if (manager.musicState != userProfileRepository.isMusicEnabled) manager.switchMusicState()
                    if (manager.soundState != userProfileRepository.isSoundEnabled) manager.switchSoundState()
                }
                "Game progress restored"
            } else {
                "Restore failed or progress changed. Your device profile was kept."
            }
            Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
        }
    }

    override fun onStop() {
        if (::userProfileRepository.isInitialized) {
            lifecycleScope.launch(Dispatchers.IO) { userProfileRepository.flushPendingWrites() }
        }
        super.onStop()
    }

    override fun onResume() {
        activityResumed = true
        if (::audioManager.isInitialized) requestGameAudioFocus()
        super.onResume()
        if (!audioFocusGranted) {
            (soundManager as? MySoundManager)?.setAudioFocusAllowed(false)
        }
    }

    override fun onPause() {
        activityResumed = false
        (soundManager as? MySoundManager)?.setAudioFocusAllowed(false)
        if (::audioManager.isInitialized) abandonGameAudioFocus()
        super.onPause()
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
}
