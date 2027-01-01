package com.ravlal.monkeypop.ui.navigation

import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ravlal.monkeypop.services.ads.AdManager
import com.ravlal.monkeypop.services.ads.ConsentManager
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.diagnostics.CrashReporter
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Event
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Parameter
import com.ravlal.monkeypop.MainActivity
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.ui.state.ActiveBooster
import com.ravlal.monkeypop.ui.state.GameHudState
import com.ravlal.monkeypop.game.GameAttemptCheckpoint
import com.ravlal.monkeypop.game.GameAttemptCheckpointCodec
import com.ravlal.monkeypop.game.MyGame
import com.ravlal.monkeypop.shop.Item
import com.ravlal.monkeypop.shop.PrizeManager
import com.ravlal.monkeypop.shop.ProductManager
import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.monkeypop.services.sound.MySoundManager
import com.ravlal.monkeypop.services.timer.LivesTimer
import com.ravlal.monkeypop.services.timer.WheelTimer
import com.ravlal.monkeypop.services.cloud.PlayGamesStats
import com.ravlal.monkeypop.services.notifications.SmartNotificationScheduler
import com.ravlal.monkeypop.services.update.AppUpdateUiState
import com.ravlal.monkeypop.ui.components.CurtainTransitionOverlay
import com.ravlal.monkeypop.ui.components.LocalGameHapticsEnabled
import com.ravlal.monkeypop.ui.components.LocalReduceMotionEnabled
import com.ravlal.monkeypop.ui.dialogs.ShopProductUi
import com.ravlal.monkeypop.ui.dialogs.CloudRestoreDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.InAppUpdateDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.UpdateDownloadBanner
import com.ravlal.monkeypop.ui.dialogs.WhatsNewDialogOverlay
import com.ravlal.monkeypop.ui.screens.GameScreen
import com.ravlal.monkeypop.ui.screens.GameScreenActions
import com.ravlal.monkeypop.ui.screens.LevelDialogData
import com.ravlal.monkeypop.ui.screens.MapScreen
import com.ravlal.monkeypop.ui.screens.MapScreenActions
import com.ravlal.monkeypop.ui.screens.MapScreenState
import com.ravlal.monkeypop.ui.screens.MenuScreen
import com.ravlal.monkeypop.ui.screens.MenuScreenActions
import com.ravlal.monkeypop.data.repository.DailyLoginPolicy
import com.ravlal.monkeypop.data.repository.DailyMissionPolicy
import com.ravlal.monkeypop.data.repository.DailyMissionStore
import com.ravlal.monkeypop.data.repository.WeeklyStarChestStore
import com.ravlal.monkeypop.data.repository.WheelSpinClaimResult
import com.ravlal.monkeypop.services.cloud.PlayGamesCloudSave
import com.ravlal.ravlal_gameengine.GameView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import androidx.compose.runtime.snapshotFlow

/** Survives Activity recreation so earned ad rewards still commit durably to Room. */
private val dailyRewardScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

private object Routes {
    const val MENU = "menu"
    const val MAP = "map"
    const val GAME = "game/{level}"
    fun game(level: Int) = "game/$level"
}

@Composable
fun MonkeyPopNavHost(mainActivity: MainActivity) {
    val repository = mainActivity.userProfileRepository
    val cloudRestoreChoice by mainActivity.cloudRestoreChoice.collectAsState(initial = null)
    val appUpdateState by mainActivity.appUpdateState.collectAsState()
    val pendingWhatsNew by mainActivity.pendingWhatsNew.collectAsState()
    val hapticsEnabled by remember(repository) {
        repository.profileFlow.map { it.hapticsEnabled }.distinctUntilChanged()
    }.collectAsState(initial = repository.isHapticsEnabled)
    val reduceMotionEnabled by remember(repository) {
        repository.profileFlow.map { it.reducedMotionEnabled }.distinctUntilChanged()
    }.collectAsState(initial = repository.isReducedMotionEnabled)
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    LaunchedEffect(currentRoute) {
        val screenName = when {
            currentRoute == Routes.MENU -> "menu"
            currentRoute == Routes.MAP -> "map"
            currentRoute?.startsWith("game") == true -> "game"
            else -> null
        }
        if (screenName != null) {
            AnalyticsTracker.logScreen(screenName)
        }
    }
    var pendingTransition by remember { mutableStateOf<(() -> Unit)?>(null) }
    var openProfile by remember { mutableStateOf(false) }
    var openDailyLogin by remember { mutableStateOf(false) }
    var openWheel by remember { mutableStateOf(false) }
    var menuHasDialog by remember { mutableStateOf(false) }
    var mapHasDialog by remember { mutableStateOf(false) }
    var suppressNextMapAutoPrompt by remember { mutableStateOf(false) }
    LaunchedEffect(currentRoute) {
        if (currentRoute != Routes.MENU) menuHasDialog = false
        if (currentRoute != Routes.MAP) mapHasDialog = false
    }
    val onSafeOverlayRoute = currentRoute == Routes.MENU || currentRoute == Routes.MAP
    val screenHasActiveDialog = (currentRoute == Routes.MENU && menuHasDialog) ||
        (currentRoute == Routes.MAP && mapHasDialog)
    val showCloudRestoreOverlay = onSafeOverlayRoute && cloudRestoreChoice != null && !screenHasActiveDialog
    var lastCloudRestoreChoice by remember { mutableStateOf(cloudRestoreChoice) }
    if (cloudRestoreChoice != null) {
        lastCloudRestoreChoice = cloudRestoreChoice
    }
    val rootOverlayActive = showCloudRestoreOverlay || (
        onSafeOverlayRoute && cloudRestoreChoice == null && (
            pendingWhatsNew != null ||
                appUpdateState is AppUpdateUiState.UpdateAvailable ||
                appUpdateState is AppUpdateUiState.ReadyToRestart
            )
        )

    LaunchedEffect(mainActivity, navController) {
        mainActivity.launcherAction.collect { action ->
            if (action == null || !mainActivity.consumeLauncherAction(action)) return@collect
            if (action == MainActivity.LauncherAction.PLAY_LEVEL &&
                navController.currentBackStackEntry?.destination?.route == Routes.GAME) return@collect
            openProfile = action == MainActivity.LauncherAction.PROFILE
            openDailyLogin = action == MainActivity.LauncherAction.DAILY_LOGIN
            openWheel = action == MainActivity.LauncherAction.DAILY_WHEEL
            navController.navigate(Routes.MAP) {
                popUpTo(Routes.MENU) { inclusive = false }
                launchSingleTop = true
            }
            if (action == MainActivity.LauncherAction.PLAY_LEVEL) {
                mainActivity.soundManager.unloadMusic()
                navController.navigate(Routes.game(mainActivity.userProfileRepository.currentLevel))
            }
        }
    }

    val navigateWithCurtain: (() -> Unit) -> Unit = { action ->
        if (pendingTransition == null) {
            pendingTransition = action
        }
    }

    CompositionLocalProvider(
        LocalGameHapticsEnabled provides hapticsEnabled,
        LocalReduceMotionEnabled provides reduceMotionEnabled
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.MENU,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
            modifier = Modifier.fillMaxSize()
        ) {
            composable(Routes.MENU) {
                MenuRoute(
                    mainActivity = mainActivity,
                    onActiveDialogChange = { menuHasDialog = it },
                    onNavigateToMap = {
                        navigateWithCurtain {
                            navController.navigate(Routes.MAP) {
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }

            composable(Routes.MAP) {
                MapRoute(
                    mainActivity = mainActivity,
                    openProfile = openProfile,
                    onProfileOpened = { openProfile = false },
                    openDailyLogin = openDailyLogin,
                    onDailyLoginOpened = { openDailyLogin = false },
                    openWheel = openWheel,
                    onWheelOpened = { openWheel = false },
                    rootOverlayActive = rootOverlayActive,
                    suppressAutoPrompt = suppressNextMapAutoPrompt,
                    onAutoPromptConsumed = { suppressNextMapAutoPrompt = false },
                    onActiveDialogChange = { mapHasDialog = it },
                    onStartGame = { level ->
                        navigateWithCurtain {
                            mainActivity.soundManager.unloadMusic()
                            navController.navigate(Routes.game(level)) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onNavigateBackToMenu = {
                        navigateWithCurtain {
                            navController.popBackStack(Routes.MENU, inclusive = false)
                        }
                    },
                    onResetComplete = {
                        navigateWithCurtain {
                            navController.navigate(Routes.MENU) {
                                popUpTo(Routes.MENU) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }

            composable(
                route = Routes.GAME,
                arguments = listOf(navArgument("level") { type = NavType.IntType })
            ) { backStackEntry ->
                val level = backStackEntry.arguments?.getInt("level") ?: 1
                GameRoute(
                    mainActivity = mainActivity,
                    level = level,
                    onWinHomeRequested = { suppressNextMapAutoPrompt = true },
                    onExitToMap = {
                        navigateWithCurtain {
                            navController.popBackStack(Routes.MAP, inclusive = false)
                        }
                    }
                )
            }
        }

        // Single hoisted curtain transition overlaying the NavHost so it closes over old screen
        // and re-opens smoothly over the new screen.
        CurtainTransitionOverlay(
            active = pendingTransition != null,
            onMidpoint = { pendingTransition?.invoke() },
            onFinished = { pendingTransition = null }
        )
        lastCloudRestoreChoice?.let { choice ->
            CloudRestoreDialogOverlay(
                visible = showCloudRestoreOverlay,
                localLevel = choice.local.currentLevel,
                localCoins = choice.local.coins,
                cloudLevel = choice.cloud.currentLevel,
                cloudCoins = choice.cloud.coins,
                onNotNow = mainActivity::dismissCloudRestorePrompt,
                onLoadCloud = mainActivity::loadCloudRestorePrompt
            )
        }

        // Non-blocking top banner while a Flexible Play Store update downloads in the background
        val downloadState = appUpdateState as? AppUpdateUiState.Downloading
        UpdateDownloadBanner(
            visible = downloadState != null,
            progress = downloadState?.progress
        )

        // Show What's New / In-App Update dialogs only on safe non-gameplay screens with no active modal.
        val allowRootPromoDialog = onSafeOverlayRoute && cloudRestoreChoice == null && !screenHasActiveDialog
        WhatsNewDialogOverlay(
            notes = if (allowRootPromoDialog) pendingWhatsNew else null,
            onOk = {
                mainActivity.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
                mainActivity.acknowledgeWhatsNew()
            }
        )
        if (allowRootPromoDialog && pendingWhatsNew == null) {
            InAppUpdateDialogOverlay(
                state = appUpdateState,
                onUpdateNow = {
                    mainActivity.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
                    mainActivity.startFlexibleAppUpdate()
                },
                onRestartToInstall = {
                    mainActivity.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
                    mainActivity.completeAppUpdate()
                },
                onLater = {
                    mainActivity.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
                    mainActivity.dismissAppUpdatePrompt()
                }
            )
        }
    }
    }
}

@Composable
private fun MenuRoute(
    mainActivity: MainActivity,
    onActiveDialogChange: (Boolean) -> Unit,
    onNavigateToMap: () -> Unit
) {
    val repo = remember(mainActivity) { mainActivity.userProfileRepository }
    val versionName = remember(mainActivity) {
        try {
            val info = mainActivity.packageManager.getPackageInfo(mainActivity.packageName, 0)
            info.versionName ?: "1.0"
        } catch (_: PackageManager.NameNotFoundException) {
            "1.0"
        }
    }
    val soundManager = remember(mainActivity) { mainActivity.soundManager as MySoundManager }

    val actions = remember(mainActivity, repo, soundManager, onNavigateToMap) {
        object : MenuScreenActions {
            override fun hasProfileName(): Boolean = repo.isProfileNameSet
            override fun onSaveProfileName(name: String): Boolean {
                val hadName = repo.isProfileNameSet
                val saved = repo.savePlayerName(name)
                if (saved) {
                    AnalyticsTracker.log(if (hadName) Event.PROFILE_UPDATED else Event.PROFILE_CREATED)
                }
                return saved
            }
            override fun getMusicEnabled(): Boolean = soundManager.musicState
            override fun getSoundEnabled(): Boolean = soundManager.soundState
            override fun getHapticsEnabled(): Boolean = repo.isHapticsEnabled
            override fun getReducedMotionEnabled(): Boolean = repo.isReducedMotionEnabled
            override fun getColorAssistEnabled(): Boolean = repo.isColorAssistEnabled
            override fun getHintEnabled(): Boolean = repo.isHintEnabled
            override fun onToggleMusic(): Boolean {
                soundManager.switchMusicState()
                val enabled = soundManager.musicState
                repo.isMusicEnabled = enabled
                mainActivity.refreshAudioFocus()
                AnalyticsTracker.log(
                    Event.SETTING_CHANGED,
                    mapOf(Parameter.SETTING_NAME to "music", Parameter.SETTING_VALUE to enabled)
                )
                return enabled
            }
            override fun onToggleSound(): Boolean {
                soundManager.switchSoundState()
                val enabled = soundManager.soundState
                repo.isSoundEnabled = enabled
                mainActivity.refreshAudioFocus()
                AnalyticsTracker.log(
                    Event.SETTING_CHANGED,
                    mapOf(Parameter.SETTING_NAME to "sound", Parameter.SETTING_VALUE to enabled)
                )
                return enabled
            }
            override fun onToggleHaptics(): Boolean {
                val enabled = !repo.isHapticsEnabled
                repo.isHapticsEnabled = enabled
                AnalyticsTracker.log(
                    Event.SETTING_CHANGED,
                    mapOf(Parameter.SETTING_NAME to "haptics", Parameter.SETTING_VALUE to enabled)
                )
                return enabled
            }
            override fun onToggleReducedMotion(): Boolean {
                repo.isReducedMotionEnabled = !repo.isReducedMotionEnabled
                AnalyticsTracker.log(
                    Event.SETTING_CHANGED,
                    mapOf(Parameter.SETTING_NAME to "reduced_motion", Parameter.SETTING_VALUE to repo.isReducedMotionEnabled)
                )
                return repo.isReducedMotionEnabled
            }
            override fun onToggleColorAssist(): Boolean {
                repo.isColorAssistEnabled = !repo.isColorAssistEnabled
                AnalyticsTracker.log(
                    Event.SETTING_CHANGED,
                    mapOf(Parameter.SETTING_NAME to "color_assist", Parameter.SETTING_VALUE to repo.isColorAssistEnabled)
                )
                return repo.isColorAssistEnabled
            }
            override fun onSetNotificationsEnabled(enabled: Boolean): Boolean {
                SmartNotificationScheduler.setEnabled(mainActivity, enabled)
                if (enabled) {
                    SmartNotificationScheduler.syncAndSchedule(mainActivity, repo)
                }
                val effective = SmartNotificationScheduler.isEffectivelyEnabled(mainActivity)
                AnalyticsTracker.log(
                    Event.SETTING_CHANGED,
                    mapOf(Parameter.SETTING_NAME to "notifications", Parameter.SETTING_VALUE to effective)
                )
                return effective
            }
            override fun onToggleHint(): Boolean {
                val next = !repo.isHintEnabled
                repo.isHintEnabled = next
                AnalyticsTracker.log(
                    Event.SETTING_CHANGED,
                    mapOf(Parameter.SETTING_NAME to "hint", Parameter.SETTING_VALUE to next)
                )
                return next
            }
            override fun onPlayButtonClick() = soundManager.playSound(MySoundEvent.BUTTON_CLICK)
            override fun onDialogShow() = soundManager.playSound(MySoundEvent.SWEEP_IN)
            override fun onDialogDismiss() = soundManager.playSound(MySoundEvent.SWEEP_OUT)
            override fun onNavigateToMap() = onNavigateToMap()
            override fun onExitApp() {
                AnalyticsTracker.log(Event.APP_EXIT_CONFIRMED)
                mainActivity.finish()
            }
        }
    }

    MenuScreen(
        versionName = versionName,
        actions = actions,
        onActiveDialogChange = onActiveDialogChange
    )
}

@Composable
private fun MapRoute(
    mainActivity: MainActivity,
    openProfile: Boolean,
    onProfileOpened: () -> Unit,
    openDailyLogin: Boolean,
    onDailyLoginOpened: () -> Unit,
    openWheel: Boolean,
    onWheelOpened: () -> Unit,
    rootOverlayActive: Boolean,
    suppressAutoPrompt: Boolean,
    onAutoPromptConsumed: () -> Unit,
    onActiveDialogChange: (Boolean) -> Unit,
    onStartGame: (Int) -> Unit,
    onNavigateBackToMenu: () -> Unit,
    onResetComplete: () -> Unit
) {
    val repo = remember(mainActivity) { mainActivity.userProfileRepository }
    val livesTimer = remember(mainActivity) { mainActivity.livesTimer }
    val wheelTimer = remember(mainActivity) { WheelTimer(mainActivity) }
    val prizeManager = remember { PrizeManager() }
    val soundManager = remember(mainActivity) { mainActivity.soundManager as MySoundManager }
    val adManager = remember(mainActivity) { mainActivity.adManager }

    val products = remember(mainActivity) {
        ProductManager(mainActivity).allProducts.map { p ->
            ShopProductUi(
                id = p.name,
                name = p.description,
                price = p.price,
                imageRes = p.drawableId
            )
        }
    }

    val state = remember(mainActivity) {
        MapScreenState(
            initialLevelStars = emptyMap(),
            initialCurrentLevel = repo.currentLevel,
            initialCoin = repo.getItemNum(Item.COIN),
            initialLives = livesTimer.livesNum,
            initialLivesTime = mainActivity.getString(R.string.txt_lives_full),
            initialLivesFull = livesTimer.isLivesFull,
            initialWheelReady = wheelTimer.isWheelReady,
            initialPlayerName = repo.playerName,
            products = products
        ).apply {
            profileNameSet = repo.isProfileNameSet
        }
    }

    LaunchedEffect(openProfile, rootOverlayActive, state.hasActiveDialog) {
        if (openProfile) {
            if (rootOverlayActive || state.hasActiveDialog) return@LaunchedEffect
            state.showPlayerName = true
            onProfileOpened()
        }
    }

    LaunchedEffect(openDailyLogin, rootOverlayActive, state.hasActiveDialog) {
        if (openDailyLogin) {
            if (rootOverlayActive || state.hasActiveDialog) return@LaunchedEffect
            state.dailyLoginStatus = repo.getDailyLoginStatus()
            state.showDailyLogin = true
            onDailyLoginOpened()
        }
    }

    LaunchedEffect(openWheel, rootOverlayActive, state.hasActiveDialog) {
        if (openWheel) {
            if (rootOverlayActive || state.hasActiveDialog) return@LaunchedEffect
            val status = repo.getWheelStatus()
            state.wheelStatus = status
            state.wheelReady = status.freeSpinAvailable
            state.wheelOpenLevelAfterPrize = false
            state.showWheel = true
            onWheelOpened()
        }
    }

    LaunchedEffect(mainActivity, state) {
        mainActivity.playGamesSignInFailed.collect { failed ->
            state.cloudSignInFailed = failed
            if (!failed) {
                PlayGamesStats.loadCurrentPlayerProfile(mainActivity) { gamer ->
                    state.gamerDisplayName = gamer.displayName
                    if (gamer.avatarBitmap != null) {
                        state.gamerAvatarBitmap = gamer.avatarBitmap
                    }
                }
            }
        }
    }

    LaunchedEffect(state.showPlayerName) {
        if (state.showPlayerName && !state.cloudSignInFailed &&
            (state.gamerAvatarBitmap == null || state.gamerDisplayName == null)
        ) {
            PlayGamesStats.loadCurrentPlayerProfile(mainActivity) { gamer ->
                state.gamerDisplayName = gamer.displayName
                if (gamer.avatarBitmap != null) {
                    state.gamerAvatarBitmap = gamer.avatarBitmap
                }
            }
        }
    }

    LaunchedEffect(state) {
        var prevShop = state.showShop
        snapshotFlow { state.showShop }.distinctUntilChanged().collect { open ->
            if (open != prevShop) {
                prevShop = open
                AnalyticsTracker.log(if (open) Event.SHOP_OPENED else Event.SHOP_CLOSED)
            }
        }
    }

    LaunchedEffect(state) {
        var prevWheel = state.showWheel
        snapshotFlow { state.showWheel }.distinctUntilChanged().collect { open ->
            if (open && !prevWheel) {
                AnalyticsTracker.log(Event.WHEEL_OPENED)
            }
            prevWheel = open
        }
    }

    LaunchedEffect(state) {
        var prevDaily = state.showDailyLogin
        snapshotFlow { state.showDailyLogin }.distinctUntilChanged().collect { open ->
            if (open && !prevDaily) {
                AnalyticsTracker.log(Event.DAILY_LOGIN_OPENED)
            }
            prevDaily = open
        }
    }

    LaunchedEffect(state) {
        val missionStore = DailyMissionStore.getInstance(mainActivity)
        val weeklyStore = WeeklyStarChestStore.getInstance(mainActivity)
        var prevMissions = state.showDailyMissions
        snapshotFlow { state.showDailyMissions }.distinctUntilChanged().collect { open ->
            if (open && !prevMissions) {
                state.dailyMissionStatus = missionStore.getStatus()
                state.weeklyStarChestStatus = weeklyStore.getStatus()
                AnalyticsTracker.log(Event.DAILY_MISSION_VIEWED)
            }
            prevMissions = open
        }
    }

    LaunchedEffect(mainActivity, state) {
        val milestoneLevel = mainActivity.pendingMilestoneLevel
        if (milestoneLevel > 0 && state.newBoosterRes == null) {
            mainActivity.pendingMilestoneLevel = 0
            state.showReward(
                drawableRes = R.drawable.banana_coin,
                title = "Milestone Bonus!",
                amountLabel = "Level $milestoneLevel • +${UserProfileEntity.LEVEL_MILESTONE_BONUS} Bananas",
                openLevelAfter = false
            )
            soundManager.playSound(MySoundEvent.PLAYER_WIN)
        }
    }

    LaunchedEffect(repo, state) {
        val missionStore = DailyMissionStore.getInstance(mainActivity)
        val weeklyStore = WeeklyStarChestStore.getInstance(mainActivity)
        state.dailyMissionStatus = missionStore.getStatus()
        state.weeklyStarChestStatus = weeklyStore.getStatus()
        repo.profileFlow.collect { profile ->
            state.completedLevels = profile.completedLevels
            state.totalStars = profile.totalStars
            state.threeStarLevels = repo.getThreeStarLevelCount()
            state.currentLevel = repo.currentLevel
            state.coin = profile.coins
            state.playerName = profile.playerName
            state.profileNameSet = profile.profileNameSet
            state.dailyLoginStatus = repo.getDailyLoginStatus()
            state.dailyMissionStatus = missionStore.getStatus()
            state.weeklyStarChestStatus = weeklyStore.getStatus()
            val wheelStatus = repo.getWheelStatus()
            state.wheelStatus = wheelStatus
            state.wheelReady = wheelStatus.freeSpinAvailable
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, livesTimer, state) {
        val listener = LivesTimer.OnLivesChangedListener { lives, timeText, isFull ->
            state.lives = lives
            state.livesTimeText = timeText
            state.livesFull = isFull
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    livesTimer.setListener(listener)
                    livesTimer.start()
                    state.completedLevels = repo.snapshot.completedLevels
                    state.currentLevel = repo.currentLevel
                    state.coin = repo.getItemNum(Item.COIN)
                    val wheelStatus = repo.getWheelStatus()
                    state.wheelStatus = wheelStatus
                    state.wheelReady = wheelStatus.freeSpinAvailable
                    state.dailyLoginStatus = repo.getDailyLoginStatus()
                    state.dailyMissionStatus = DailyMissionStore.getInstance(mainActivity).getStatus()
                    state.weeklyStarChestStatus = WeeklyStarChestStore.getInstance(mainActivity).getStatus()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    livesTimer.stop()
                    livesTimer.setListener(null)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            livesTimer.stop()
            livesTimer.setListener(null)
        }
    }

    val showAdWithFallback: (AdManager.Reward, AdManager.AdRewardListener, () -> Unit) -> Unit = { kind, listener, retry ->
        if (!adManager.showRewardAd(kind, listener)) {
            state.pendingRetryAction = if (!AdManager.ADS_ENABLED) {
                null
            } else {
                {
                    mainActivity.lifecycleScope.launch {
                        val proceedWithRetry: () -> Unit = {
                            if (!mainActivity.isFinishing && !mainActivity.isDestroyed) {
                                mainActivity.initializeAdsAfterConsent()
                                adManager.requestAd(kind)
                                mainActivity.lifecycleScope.launch {
                                    delay(1.seconds)
                                    if (mainActivity.isFinishing || mainActivity.isDestroyed) return@launch
                                    retry()
                                }
                            }
                        }
                        if (ConsentManager.adsConsentGranted.value) {
                            proceedWithRetry()
                        } else {
                            ConsentManager.gatherConsent(mainActivity) { canRequestAds ->
                                if (canRequestAds) {
                                    proceedWithRetry()
                                } else if (!mainActivity.isFinishing && !mainActivity.isDestroyed) {
                                    state.showError = true
                                    soundManager.playSound(MySoundEvent.SWEEP_IN)
                                }
                            }
                        }
                    }
                }
            }
            state.showError = true
            soundManager.playSound(MySoundEvent.SWEEP_IN)
        }
    }

    fun resolveWheelPrize(degreeMod360: Int) = prizeManager.prizeForDegree(degreeMod360)

    fun refreshWheelStatus() {
        val status = repo.getWheelStatus()
        state.wheelStatus = status
        state.wheelReady = status.freeSpinAvailable
    }

    val grantWheelPrize: suspend (Int, String, Boolean) -> Pair<WheelSpinClaimResult, Int> = { degreeMod360, transactionId, freeSpin ->
        val prize = resolveWheelPrize(degreeMod360)
        val outcome = repo.claimWheelSpinDurably(
            name = prize.name,
            delta = prize.num,
            transactionId = transactionId,
            freeSpin = freeSpin
        )
        refreshWheelStatus()
        if (outcome == WheelSpinClaimResult.COMMITTED) {
            state.coin = repo.getItemNum(Item.COIN)
            AnalyticsTracker.log(
                Event.WHEEL_SPUN,
                mapOf(
                    Parameter.PAYMENT_METHOD to if (freeSpin) "free" else "ad",
                    Parameter.PRIZE_ID to prize.name,
                )
            )
            AnalyticsTracker.log(
                Event.WHEEL_REWARD_CLAIMED,
                mapOf(
                    Parameter.REWARD_TYPE to prize.name,
                    Parameter.REWARD_AMOUNT to prize.num,
                )
            )
            outcome to prize.drawableResId
        } else {
            outcome to 0
        }
    }

    fun showDailyRewardCelebration(
        reward: com.ravlal.monkeypop.data.repository.DailyReward,
        multiplier: Int,
        title: String
    ) {
        val qty = (reward.amount.toLong() * multiplier).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val drawable = when (reward.item) {
            Item.COIN -> when (qty) {
                UserProfileEntity.WHEEL_SMALL_COIN_REWARD -> R.drawable.product_coin_50
                UserProfileEntity.WHEEL_LARGE_COIN_REWARD -> R.drawable.product_coin_150
                else -> R.drawable.banana_coin
            }
            Item.COLOR_BALL -> R.drawable.product_color_ball
            Item.FIREBALL -> R.drawable.product_fireball
            Item.BOMB -> R.drawable.product_bomb
            else -> R.drawable.banana_coin
        }
        state.showReward(
            drawableRes = drawable,
            title = title,
            amountLabel = DailyLoginPolicy.formatRewardSummary(reward, multiplier),
            openLevelAfter = false
        )
        soundManager.playSound(MySoundEvent.PLAYER_WIN)
    }

    val shopAdPrefs = remember(mainActivity) {
        mainActivity.getSharedPreferences("shop_ad_limits", android.content.Context.MODE_PRIVATE)
    }

    fun shopAdCoinUsedToday(): Int {
        val rawToday = DailyLoginPolicy.localEpochDay(System.currentTimeMillis())
        val storedDay = shopAdPrefs.getLong("ad_coin_day", 0L)
        return if (rawToday > storedDay) 0 else shopAdPrefs.getInt("ad_coin_used", 0).coerceAtLeast(0)
    }

    fun recordShopAdCoinClaim() {
        val rawToday = DailyLoginPolicy.localEpochDay(System.currentTimeMillis())
        val storedDay = shopAdPrefs.getLong("ad_coin_day", 0L)
        val effectiveDay = maxOf(rawToday, storedDay)
        val nextUsed = if (rawToday > storedDay) 1 else (shopAdPrefs.getInt("ad_coin_used", 0) + 1)
        shopAdPrefs.edit()
            .putLong("ad_coin_day", effectiveDay)
            .putInt("ad_coin_used", nextUsed.coerceAtMost(UserProfileEntity.AD_COIN_DAILY_CAP))
            .apply()
    }

    fun persistBananaAdReward(transactionId: String) {
        repo.enqueueDurableItemTransaction(
            Item.COIN,
            UserProfileEntity.AD_COIN_REWARD,
            transactionId,
            "reward-ad"
        ) { committed ->
            if (!mainActivity.isFinishing && !mainActivity.isDestroyed) {
                if (committed) {
                    recordShopAdCoinClaim()
                    val balance = repo.getItemNum(Item.COIN)
                    state.coin = balance
                    AnalyticsTracker.log(
                        Event.COINS_EARNED,
                        mapOf(
                            Parameter.SOURCE to "banana_ad",
                            Parameter.AMOUNT to UserProfileEntity.AD_COIN_REWARD,
                            Parameter.BALANCE to balance,
                        )
                    )
                    state.showReward(R.drawable.product_coin_25)
                    soundManager.playSound(MySoundEvent.PLAYER_WIN)
                } else {
                    state.pendingRetryAction = { persistBananaAdReward(transactionId) }
                    state.showError = true
                }
            }
        }
    }

    fun startAdWheelSpin(target: Int, transactionId: String) {
        if (state.wheelSpinPending) return
        state.wheelSpinPending = true
        val prize = resolveWheelPrize(target % 360)
        repo.enqueueWheelSpinTransaction(
            name = prize.name,
            delta = prize.num,
            transactionId = transactionId,
            freeSpin = false
        ) { outcome ->
            state.wheelSpinPending = false
            refreshWheelStatus()
            when (outcome) {
                WheelSpinClaimResult.COMMITTED -> {
                    state.coin = repo.getItemNum(Item.COIN)
                    AnalyticsTracker.log(
                        Event.WHEEL_SPUN,
                        mapOf(
                            Parameter.PAYMENT_METHOD to "ad",
                            Parameter.PRIZE_ID to prize.name,
                        )
                    )
                    AnalyticsTracker.log(
                        Event.WHEEL_REWARD_CLAIMED,
                        mapOf(
                            Parameter.REWARD_TYPE to prize.name,
                            Parameter.REWARD_AMOUNT to prize.num,
                        )
                    )
                    if (state.showWheel) {
                        state.preparedWheelPrizeRes = prize.drawableResId
                        state.wheelTargetDegree = target
                        state.wheelSpinToken += 1
                    } else {
                        // Player closed wheel before ad payout finished: still show celebration.
                        val seg = PrizeManager.segmentForDegree(target)
                        state.showReward(
                            drawableRes = prize.drawableResId,
                            title = "Wheel Prize!",
                            amountLabel = seg.rewardLabel,
                            openLevelAfter = false
                        )
                        soundManager.playSound(MySoundEvent.PLAYER_WIN)
                    }
                }
                WheelSpinClaimResult.INELIGIBLE -> Unit
                WheelSpinClaimResult.RETRYABLE_FAILURE -> {
                    state.pendingRetryAction = { startAdWheelSpin(target, transactionId) }
                    state.showError = true
                }
            }
        }
    }

    val actions = remember(mainActivity, state) {
        object : MapScreenActions {
            override suspend fun getLevelStars(first: Int, last: Int) = repo.getLevelStars(first, last)
            override fun canResetTestProgress(): Boolean = mainActivity.debugFeaturesEnabled
            override fun onResetTestProgress() {
                mainActivity.lifecycleScope.launch {
                    val result = mainActivity.resetTestProgress()
                    state.resettingTestProgress = false
                    if (result == PlayGamesCloudSave.Result.Restored) {
                        AnalyticsTracker.log(Event.PROFILE_RESET, mapOf(Parameter.SOURCE to "debug_reset"))
                        if (soundManager.musicState != repo.isMusicEnabled) soundManager.switchMusicState()
                        if (soundManager.soundState != repo.isSoundEnabled) soundManager.switchSoundState()
                        mainActivity.refreshAudioFocus()
                        Toast.makeText(
                            mainActivity,
                            mainActivity.getString(R.string.txt_test_progress_reset),
                            Toast.LENGTH_LONG
                        ).show()
                        onResetComplete()
                    } else {
                        val message = when (result) {
                            PlayGamesCloudSave.Result.Offline -> mainActivity.getString(R.string.txt_reset_offline)
                            PlayGamesCloudSave.Result.NotSignedIn -> mainActivity.getString(R.string.txt_reset_not_signed_in)
                            PlayGamesCloudSave.Result.Conflict -> mainActivity.getString(R.string.txt_reset_conflict)
                            else -> mainActivity.getString(R.string.txt_reset_unconfirmed)
                        }
                        Toast.makeText(mainActivity, message, Toast.LENGTH_LONG).show()
                    }
                }
            }
            override fun getMusicEnabled(): Boolean = soundManager.musicState
            override fun getSoundEnabled(): Boolean = soundManager.soundState
            override fun getHapticsEnabled(): Boolean = repo.isHapticsEnabled
            override fun getReducedMotionEnabled(): Boolean = repo.isReducedMotionEnabled
            override fun getColorAssistEnabled(): Boolean = repo.isColorAssistEnabled
            override fun getHintEnabled(): Boolean = repo.isHintEnabled
            override fun onToggleMusic(): Boolean {
                soundManager.switchMusicState()
                val enabled = soundManager.musicState
                repo.isMusicEnabled = enabled
                mainActivity.refreshAudioFocus()
                AnalyticsTracker.log(
                    Event.SETTING_CHANGED,
                    mapOf(Parameter.SETTING_NAME to "music", Parameter.SETTING_VALUE to enabled)
                )
                return enabled
            }
            override fun onToggleSound(): Boolean {
                soundManager.switchSoundState()
                val enabled = soundManager.soundState
                repo.isSoundEnabled = enabled
                mainActivity.refreshAudioFocus()
                AnalyticsTracker.log(
                    Event.SETTING_CHANGED,
                    mapOf(Parameter.SETTING_NAME to "sound", Parameter.SETTING_VALUE to enabled)
                )
                return enabled
            }
            override fun onToggleHaptics(): Boolean {
                val enabled = !repo.isHapticsEnabled
                repo.isHapticsEnabled = enabled
                AnalyticsTracker.log(
                    Event.SETTING_CHANGED,
                    mapOf(Parameter.SETTING_NAME to "haptics", Parameter.SETTING_VALUE to enabled)
                )
                return enabled
            }
            override fun onToggleReducedMotion(): Boolean {
                repo.isReducedMotionEnabled = !repo.isReducedMotionEnabled
                AnalyticsTracker.log(
                    Event.SETTING_CHANGED,
                    mapOf(Parameter.SETTING_NAME to "reduced_motion", Parameter.SETTING_VALUE to repo.isReducedMotionEnabled)
                )
                return repo.isReducedMotionEnabled
            }
            override fun onToggleColorAssist(): Boolean {
                repo.isColorAssistEnabled = !repo.isColorAssistEnabled
                AnalyticsTracker.log(
                    Event.SETTING_CHANGED,
                    mapOf(Parameter.SETTING_NAME to "color_assist", Parameter.SETTING_VALUE to repo.isColorAssistEnabled)
                )
                return repo.isColorAssistEnabled
            }
            override fun getNotificationsEnabled(): Boolean =
                SmartNotificationScheduler.isEffectivelyEnabled(mainActivity)
            override fun onSetNotificationsEnabled(enabled: Boolean): Boolean {
                SmartNotificationScheduler.setEnabled(mainActivity, enabled)
                if (enabled) {
                    SmartNotificationScheduler.syncAndSchedule(mainActivity, repo)
                }
                val effective = SmartNotificationScheduler.isEffectivelyEnabled(mainActivity)
                AnalyticsTracker.log(
                    Event.SETTING_CHANGED,
                    mapOf(Parameter.SETTING_NAME to "notifications", Parameter.SETTING_VALUE to effective)
                )
                return effective
            }
            override fun onToggleHint(): Boolean {
                val next = !repo.isHintEnabled
                repo.isHintEnabled = next
                AnalyticsTracker.log(
                    Event.SETTING_CHANGED,
                    mapOf(Parameter.SETTING_NAME to "hint", Parameter.SETTING_VALUE to next)
                )
                return next
            }
            override fun onButtonClick() = soundManager.playSound(MySoundEvent.BUTTON_CLICK)
            override fun onDialogShow() = soundManager.playSound(MySoundEvent.SWEEP_IN)
            override fun onDialogDismiss() = soundManager.playSound(MySoundEvent.SWEEP_OUT)
            override fun onWheelSpinSound() = soundManager.playSound(MySoundEvent.WHEEL_SPIN)
            override fun onPlayWinSound() = soundManager.playSound(MySoundEvent.PLAYER_WIN)

            override suspend fun getLevelDialogData(level: Int): LevelDialogData? = withContext(Dispatchers.IO) {
                try {
                    val myLevel = mainActivity.levelManager.getLevel(level) as? MyLevel ?: return@withContext null
                    val levelType = myLevel.mLevelType ?: return@withContext null
                    val targetText = if (levelType == LevelType.TICKING_BOMB && myLevel.mLevel >= 401) {
                        R.string.txt_level_type_ticking_bomb_penalty
                    } else {
                        levelType.targetStringId
                    }
                    LevelDialogData(
                        level = myLevel.mLevel,
                        stars = repo.getLevelStar(level).coerceAtLeast(0),
                        targetTextRes = targetText,
                        monkeyRes = levelType.animalDrawableId
                    )
                } catch (error: RuntimeException) {
                    com.ravlal.monkeypop.services.diagnostics.CrashReporter.recordNonFatal(
                        "map_level_dialog_load_failed",
                        error,
                        mapOf("level" to level.toString())
                    )
                    null
                }
            }

            override fun isWheelReady(): Boolean = wheelTimer.isWheelReady
            override fun onRefreshWheelStatus() = refreshWheelStatus()
            override suspend fun onWheelSpinReward(degreeMod360: Int, transactionId: String, freeSpin: Boolean): Pair<WheelSpinClaimResult, Int> {
                return grantWheelPrize(degreeMod360, transactionId, freeSpin)
            }

            override fun onRequestWheelAd() {
                refreshWheelStatus()
                if (state.wheelSpinPending || !state.wheelStatus.canWatchAd) return
                showAdWithFallback(AdManager.Reward.SPIN, object : AdManager.AdRewardListener {
                    override fun onEarnReward(transactionId: String) {
                        startAdWheelSpin(
                            PrizeManager.pickWeightedTargetDegree(),
                            "$transactionId:wheel-payout"
                        )
                    }
                    override fun onLossReward() = Unit
                }, ::onRequestWheelAd)
            }

            override fun onRequestCoinAd() {
                if (shopAdCoinUsedToday() >= UserProfileEntity.AD_COIN_DAILY_CAP) {
                    android.widget.Toast.makeText(
                        mainActivity,
                        "Daily limit reached (${UserProfileEntity.AD_COIN_DAILY_CAP}/${UserProfileEntity.AD_COIN_DAILY_CAP}). Come back tomorrow!",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                    return
                }
                showAdWithFallback(AdManager.Reward.BANANAS, object : AdManager.AdRewardListener {
                    override fun onEarnReward(transactionId: String) {
                        persistBananaAdReward(transactionId)
                    }
                    override fun onLossReward() = Unit
                }, ::onRequestCoinAd)
            }

            override fun onRequestLivesAd() {
                // Lives are disabled; no rewarded ad unit is configured for them.
            }

            override fun onRefreshDailyLogin() {
                state.dailyLoginStatus = repo.getDailyLoginStatus()
            }

            override fun onClaimDailyLoginToday() {
                if (state.dailyLoginInFlight) return
                val status = repo.getDailyLoginStatus()
                if (!status.canClaimToday) {
                    state.dailyLoginStatus = status
                    return
                }
                val cycle = status.cycle
                val dayIndex = status.todayIndex
                val reward = status.todayEntry.reward
                state.dailyLoginInFlight = true
                // Canonical per-(cycle, day) receipt key guarantees idempotency across retries/restarts/races.
                val txId = "daily:$cycle:$dayIndex:claim"
                dailyRewardScope.launch {
                    val ok = try {
                        repo.claimDailyLoginDurably(
                            dayIndex = dayIndex,
                            multiplier = 1,
                            isRecovery = false,
                            transactionId = txId,
                            expectedCycle = cycle
                        )
                    } finally {
                        state.dailyLoginInFlight = false
                        state.dailyLoginStatus = repo.getDailyLoginStatus()
                    }
                    if (!mainActivity.isFinishing && !mainActivity.isDestroyed) {
                        if (ok) {
                            state.coin = repo.getItemNum(Item.COIN)
                            AnalyticsTracker.log(
                                Event.DAILY_REWARD_CLAIMED,
                                mapOf(
                                    Parameter.DAY_INDEX to dayIndex,
                                    Parameter.REWARD_TYPE to reward.item,
                                    Parameter.REWARD_AMOUNT to reward.amount,
                                    Parameter.PAYMENT_METHOD to "free",
                                )
                            )
                            showDailyRewardCelebration(
                                reward = reward,
                                multiplier = 1,
                                title = mainActivity.getString(R.string.txt_daily_reward_title)
                            )
                        } else {
                            state.showError = true
                        }
                    }
                }
            }

            override fun onRequestDailyLogin2xAd() {
                if (!AdManager.ADS_ENABLED || state.dailyLoginInFlight) return
                val status = repo.getDailyLoginStatus()
                if (!status.canClaimToday) {
                    state.dailyLoginStatus = status
                    return
                }
                val dayIndex = status.todayIndex
                val cycle = status.cycle
                val reward = status.todayEntry.reward
                showAdWithFallback(AdManager.Reward.BANANAS, object : AdManager.AdRewardListener {
                    override fun onEarnReward(transactionId: String) {
                        if (state.dailyLoginInFlight) return
                        state.dailyLoginInFlight = true
                        dailyRewardScope.launch {
                            val ok = try {
                                repo.claimDailyLoginDurably(
                                    dayIndex = dayIndex,
                                    multiplier = 2,
                                    isRecovery = false,
                                    // Canonical per-(cycle, day) receipt key prevents 1x + 2x double claims.
                                    transactionId = "daily:$cycle:$dayIndex:claim",
                                    expectedCycle = cycle
                                )
                            } finally {
                                state.dailyLoginInFlight = false
                                state.dailyLoginStatus = repo.getDailyLoginStatus()
                            }
                            if (!mainActivity.isFinishing && !mainActivity.isDestroyed) {
                                if (ok) {
                                    state.coin = repo.getItemNum(Item.COIN)
                                    AnalyticsTracker.log(
                                        Event.DAILY_REWARD_CLAIMED,
                                        mapOf(
                                            Parameter.DAY_INDEX to dayIndex,
                                            Parameter.REWARD_TYPE to reward.item,
                                            Parameter.REWARD_AMOUNT to reward.amount * 2,
                                            Parameter.PAYMENT_METHOD to "ad_2x",
                                        )
                                    )
                                    showDailyRewardCelebration(
                                        reward = reward,
                                        multiplier = 2,
                                        title = mainActivity.getString(R.string.txt_daily_reward_2x_title)
                                    )
                                } else {
                                    state.showError = true
                                }
                            }
                        }
                    }
                    override fun onLossReward() = Unit
                }, ::onRequestDailyLogin2xAd)
            }

            override fun onRequestDailyLoginRecoverAd(dayIndex: Int) {
                if (!AdManager.ADS_ENABLED || state.dailyLoginInFlight) return
                val status = repo.getDailyLoginStatus()
                val cycle = status.cycle
                val entry = status.entries.getOrNull(dayIndex) ?: return
                if (entry.state != com.ravlal.monkeypop.data.repository.DailyDayState.MISSED_RECOVERABLE) return
                showAdWithFallback(AdManager.Reward.BANANAS, object : AdManager.AdRewardListener {
                    override fun onEarnReward(transactionId: String) {
                        if (state.dailyLoginInFlight) return
                        state.dailyLoginInFlight = true
                        dailyRewardScope.launch {
                            val ok = try {
                                repo.claimDailyLoginDurably(
                                    dayIndex = dayIndex,
                                    multiplier = 1,
                                    isRecovery = true,
                                    transactionId = "daily:$cycle:$dayIndex:recover",
                                    expectedCycle = cycle
                                )
                            } finally {
                                state.dailyLoginInFlight = false
                                state.dailyLoginStatus = repo.getDailyLoginStatus()
                            }
                            if (!mainActivity.isFinishing && !mainActivity.isDestroyed) {
                                if (ok) {
                                    state.coin = repo.getItemNum(Item.COIN)
                                    AnalyticsTracker.log(
                                        Event.DAILY_REWARD_CLAIMED,
                                        mapOf(
                                            Parameter.DAY_INDEX to dayIndex,
                                            Parameter.REWARD_TYPE to entry.reward.item,
                                            Parameter.REWARD_AMOUNT to entry.reward.amount,
                                            Parameter.PAYMENT_METHOD to "ad_recover",
                                        )
                                    )
                                    showDailyRewardCelebration(
                                        reward = entry.reward,
                                        multiplier = 1,
                                        title = mainActivity.getString(
                                            R.string.txt_daily_reward_recovered_title,
                                            entry.reward.day
                                        )
                                    )
                                } else {
                                    state.showError = true
                                }
                            }
                        }
                    }
                    override fun onLossReward() = Unit
                }) { onRequestDailyLoginRecoverAd(dayIndex) }
            }

            override fun onRefreshDailyMissions() {
                state.dailyMissionStatus = DailyMissionStore.getInstance(mainActivity).getStatus()
                state.weeklyStarChestStatus = WeeklyStarChestStore.getInstance(mainActivity).getStatus()
            }

            override fun onClaimDailyMission(missionId: String) {
                if (state.dailyMissionsInFlight) return
                val missionStore = DailyMissionStore.getInstance(mainActivity)
                val entry = missionStore.markMissionClaimed(missionId) ?: run {
                    state.dailyMissionStatus = missionStore.getStatus()
                    return
                }
                state.dailyMissionsInFlight = true
                state.dailyMissionStatus = missionStore.getStatus()
                val txId = "mission:${entry.mission.id}"
                dailyRewardScope.launch {
                    val ok = try {
                        repo.addItemDurably(
                            name = Item.COIN,
                            delta = entry.rewardCoins,
                            transactionId = txId,
                            operation = "daily-mission-claim"
                        )
                    } finally {
                        state.dailyMissionsInFlight = false
                    }
                    if (!mainActivity.isFinishing && !mainActivity.isDestroyed) {
                        if (ok) {
                            state.coin = repo.getItemNum(Item.COIN)
                            state.dailyMissionStatus = missionStore.getStatus()
                            state.showReward(
                                drawableRes = R.drawable.banana_coin,
                                title = "Mission Complete!",
                                amountLabel = "+${entry.rewardCoins} Bananas",
                                openLevelAfter = false
                            )
                            soundManager.playSound(MySoundEvent.PLAYER_WIN)
                        } else {
                            missionStore.rollbackMissionClaim(missionId)
                            state.dailyMissionStatus = missionStore.getStatus()
                            state.showError = true
                        }
                    }
                }
            }

            override fun onClaimDailyMissionChest() {
                if (state.dailyMissionsInFlight) return
                val missionStore = DailyMissionStore.getInstance(mainActivity)
                val day = missionStore.getStatus().effectiveDay
                val reward = missionStore.markChestClaimed(watchedAd = false) ?: run {
                    state.dailyMissionStatus = missionStore.getStatus()
                    return
                }
                state.dailyMissionsInFlight = true
                state.dailyMissionStatus = missionStore.getStatus()
                dailyRewardScope.launch {
                    val coinsOk = try {
                        repo.addItemDurably(
                            name = Item.COIN,
                            delta = reward.coins,
                            transactionId = "mission-chest:$day:coins",
                            operation = "daily-mission-chest"
                        )
                    } catch (_: Exception) {
                        false
                    }
                    state.dailyMissionsInFlight = false
                    if (!mainActivity.isFinishing && !mainActivity.isDestroyed) {
                        if (coinsOk) {
                            state.coin = repo.getItemNum(Item.COIN)
                            state.dailyMissionStatus = missionStore.getStatus()
                            state.showReward(
                                drawableRes = R.drawable.banana_coin,
                                title = "5/5 Bonus Chest!",
                                amountLabel = "+${reward.coins} Bananas",
                                openLevelAfter = false
                            )
                            soundManager.playSound(MySoundEvent.PLAYER_WIN)
                        } else {
                            missionStore.rollbackChestClaim()
                            state.dailyMissionStatus = missionStore.getStatus()
                            state.showError = true
                        }
                    }
                }
            }

            override fun onClaimDailyMissionChestBoosterAd() {
                if (!AdManager.ADS_ENABLED || state.dailyMissionsInFlight) return
                val missionStore = DailyMissionStore.getInstance(mainActivity)
                val currentStatus = missionStore.getStatus()
                if (!currentStatus.chestReady) {
                    state.dailyMissionStatus = currentStatus
                    return
                }
                val day = currentStatus.effectiveDay
                val retry: () -> Unit = { onClaimDailyMissionChestBoosterAd() }
                showAdWithFallback(
                    AdManager.Reward.BANANAS,
                    object : AdManager.AdRewardListener {
                        override fun onEarnReward(transactionId: String) {
                            val reward = missionStore.markChestClaimed(watchedAd = true) ?: run {
                                state.dailyMissionStatus = missionStore.getStatus()
                                return
                            }
                            state.dailyMissionsInFlight = true
                            state.dailyMissionStatus = missionStore.getStatus()
                            dailyRewardScope.launch {
                                val coinsOk = try {
                                    repo.addItemDurably(
                                        name = Item.COIN,
                                        delta = reward.coins,
                                        transactionId = "$transactionId:mission-chest:$day:coins",
                                        operation = "daily-mission-chest-ad"
                                    )
                                } catch (_: Exception) {
                                    false
                                }
                                val boosterTxId = "$transactionId:mission-chest:$day:booster"
                                val grantBoosterAndFinish: () -> Unit = {
                                    if (!state.dailyMissionsInFlight) {
                                        state.dailyMissionsInFlight = true
                                        dailyRewardScope.launch {
                                            val retryBoosterOk = try {
                                                repo.addItemDurably(
                                                    name = reward.boosterItem,
                                                    delta = reward.boosterAmount,
                                                    transactionId = boosterTxId,
                                                    operation = "daily-mission-chest-ad"
                                                )
                                            } catch (_: Exception) {
                                                false
                                            }
                                            state.dailyMissionsInFlight = false
                                            if (!mainActivity.isFinishing && !mainActivity.isDestroyed) {
                                                if (retryBoosterOk) {
                                                    state.coin = repo.getItemNum(Item.COIN)
                                                    state.dailyMissionStatus = missionStore.getStatus()
                                                    state.pendingRetryAction = null
                                                    val boosterDrawable = when (reward.boosterItem) {
                                                        Item.COLOR_BALL -> R.drawable.product_color_ball
                                                        Item.FIREBALL -> R.drawable.product_fireball
                                                        Item.BOMB -> R.drawable.product_bomb
                                                        else -> R.drawable.banana_coin
                                                    }
                                                    state.showReward(
                                                        drawableRes = boosterDrawable,
                                                        title = "5/5 Bonus Chest!",
                                                        amountLabel = "+${reward.coins} Bananas & 1 ${DailyMissionPolicy.boosterDisplayName(reward.boosterItem)}",
                                                        openLevelAfter = false
                                                    )
                                                    soundManager.playSound(MySoundEvent.PLAYER_WIN)
                                                } else {
                                                    CrashReporter.recordNonFatalMessage(
                                                        tag = "mission_chest_booster_retry_failed",
                                                        message = "Failed to retry booster grant after coins committed",
                                                        metadata = mapOf("item" to reward.boosterItem, "day" to day.toString())
                                                    )
                                                    state.showError = true
                                                    soundManager.playSound(MySoundEvent.SWEEP_IN)
                                                }
                                            }
                                        }
                                    }
                                }
                                val boosterOk = if (coinsOk) {
                                    try {
                                        repo.addItemDurably(
                                            name = reward.boosterItem,
                                            delta = reward.boosterAmount,
                                            transactionId = boosterTxId,
                                            operation = "daily-mission-chest-ad"
                                        )
                                    } catch (_: Exception) {
                                        false
                                    }
                                } else false
                                state.dailyMissionsInFlight = false
                                if (!mainActivity.isFinishing && !mainActivity.isDestroyed) {
                                    if (coinsOk && boosterOk) {
                                        state.coin = repo.getItemNum(Item.COIN)
                                        state.dailyMissionStatus = missionStore.getStatus()
                                        val boosterDrawable = when (reward.boosterItem) {
                                            Item.COLOR_BALL -> R.drawable.product_color_ball
                                            Item.FIREBALL -> R.drawable.product_fireball
                                            Item.BOMB -> R.drawable.product_bomb
                                            else -> R.drawable.banana_coin
                                        }
                                        state.showReward(
                                            drawableRes = boosterDrawable,
                                            title = "5/5 Bonus Chest!",
                                            amountLabel = "+${reward.coins} Bananas & 1 ${DailyMissionPolicy.boosterDisplayName(reward.boosterItem)}",
                                            openLevelAfter = false
                                        )
                                        soundManager.playSound(MySoundEvent.PLAYER_WIN)
                                    } else {
                                        if (!coinsOk) {
                                            missionStore.rollbackChestClaim()
                                        } else {
                                            // Keep chest marked claimed so coins cannot be double-granted; retry only the booster.
                                            CrashReporter.recordNonFatalMessage(
                                                tag = "mission_chest_booster_failed",
                                                message = "Coins committed but booster grant failed",
                                                metadata = mapOf("item" to reward.boosterItem, "day" to day.toString())
                                            )
                                            state.coin = repo.getItemNum(Item.COIN)
                                            state.pendingRetryAction = grantBoosterAndFinish
                                        }
                                        state.dailyMissionStatus = missionStore.getStatus()
                                        state.showError = true
                                        soundManager.playSound(MySoundEvent.SWEEP_IN)
                                    }
                                }
                            }
                        }

                        override fun onLossReward() = Unit
                    },
                    retry
                )
            }

            override fun onClaimWeeklyStarChest() {
                if (state.dailyMissionsInFlight) return
                val weeklyStore = WeeklyStarChestStore.getInstance(mainActivity)
                val reward = weeklyStore.markChestClaimed(watchedAd = false) ?: run {
                    state.weeklyStarChestStatus = weeklyStore.getStatus()
                    return
                }
                state.dailyMissionsInFlight = true
                state.weeklyStarChestStatus = weeklyStore.getStatus()
                dailyRewardScope.launch {
                    val coinsOk = try {
                        repo.addItemDurably(
                            name = Item.COIN,
                            delta = reward.coins,
                            transactionId = "weekly-star-chest:${reward.weekKey}:coins",
                            operation = "weekly_star_chest_free"
                        )
                    } catch (_: Exception) {
                        false
                    }
                    state.dailyMissionsInFlight = false
                    if (!mainActivity.isFinishing && !mainActivity.isDestroyed) {
                        if (coinsOk) {
                            state.coin = repo.getItemNum(Item.COIN)
                            state.weeklyStarChestStatus = weeklyStore.getStatus()
                            AnalyticsTracker.log(
                                Event.DAILY_MISSION_CLAIMED,
                                mapOf(
                                    Parameter.MISSION_ID to "weekly-star-chest-${reward.weekKey}",
                                    Parameter.MISSION_TYPE to "weekly_star_chest_free",
                                    Parameter.REWARD_AMOUNT to reward.coins
                                )
                            )
                            state.showReward(
                                drawableRes = R.drawable.banana_coin,
                                title = "Weekly Star Chest!",
                                amountLabel = "+${reward.coins} Bananas",
                                openLevelAfter = false
                            )
                            soundManager.playSound(MySoundEvent.PLAYER_WIN)
                        } else {
                            weeklyStore.rollbackChestClaim()
                            state.weeklyStarChestStatus = weeklyStore.getStatus()
                            state.showError = true
                        }
                    }
                }
            }

            override fun onClaimWeeklyStarChestBoosterAd() {
                if (!AdManager.ADS_ENABLED || state.dailyMissionsInFlight) return
                val weeklyStore = WeeklyStarChestStore.getInstance(mainActivity)
                val currentStatus = weeklyStore.getStatus()
                if (!currentStatus.isReady) {
                    state.weeklyStarChestStatus = currentStatus
                    return
                }
                val retry: () -> Unit = { onClaimWeeklyStarChestBoosterAd() }
                showAdWithFallback(
                    AdManager.Reward.BANANAS,
                    object : AdManager.AdRewardListener {
                        override fun onEarnReward(transactionId: String) {
                            val reward = weeklyStore.markChestClaimed(watchedAd = true) ?: run {
                                state.weeklyStarChestStatus = weeklyStore.getStatus()
                                return
                            }
                            state.dailyMissionsInFlight = true
                            state.weeklyStarChestStatus = weeklyStore.getStatus()
                            dailyRewardScope.launch {
                                val coinsOk = try {
                                    repo.addItemDurably(
                                        name = Item.COIN,
                                        delta = reward.coins,
                                        transactionId = "$transactionId:weekly-star-chest:${reward.weekKey}:coins",
                                        operation = "weekly_star_chest_ad"
                                    )
                                } catch (_: Exception) {
                                    false
                                }
                                val boosterItem = reward.boosterItem
                                val boosterTxId = "$transactionId:weekly-star-chest:${reward.weekKey}:booster"
                                val retryBoosterOnly: () -> Unit = {
                                    if (!state.dailyMissionsInFlight && boosterItem != null && reward.boosterAmount > 0) {
                                        state.dailyMissionsInFlight = true
                                        dailyRewardScope.launch {
                                            val retryBoosterOk = try {
                                                repo.addItemDurably(
                                                    name = boosterItem,
                                                    delta = reward.boosterAmount,
                                                    transactionId = boosterTxId,
                                                    operation = "weekly_star_chest_ad"
                                                )
                                            } catch (_: Exception) {
                                                false
                                            }
                                            state.dailyMissionsInFlight = false
                                            if (!mainActivity.isFinishing && !mainActivity.isDestroyed) {
                                                if (retryBoosterOk) {
                                                    state.coin = repo.getItemNum(Item.COIN)
                                                    state.weeklyStarChestStatus = weeklyStore.getStatus()
                                                    state.pendingRetryAction = null
                                                    AnalyticsTracker.log(
                                                        Event.DAILY_MISSION_CLAIMED,
                                                        mapOf(
                                                            Parameter.MISSION_ID to "weekly-star-chest-${reward.weekKey}",
                                                            Parameter.MISSION_TYPE to "weekly_star_chest_ad",
                                                            Parameter.REWARD_AMOUNT to reward.coins
                                                        )
                                                    )
                                                    state.showReward(
                                                        drawableRes = R.drawable.product_color_ball,
                                                        title = "Weekly Star Chest!",
                                                        amountLabel = "+${reward.coins} Bananas & 1 Color Ball",
                                                        openLevelAfter = false
                                                    )
                                                    soundManager.playSound(MySoundEvent.PLAYER_WIN)
                                                } else {
                                                    CrashReporter.recordNonFatalMessage(
                                                        tag = "weekly_chest_booster_retry_failed",
                                                        message = "Failed to retry weekly booster grant after coins committed",
                                                        metadata = mapOf("item" to boosterItem, "week" to reward.weekKey.toString())
                                                    )
                                                    state.showError = true
                                                    soundManager.playSound(MySoundEvent.SWEEP_IN)
                                                }
                                            }
                                        }
                                    }
                                }
                                val boosterOk = if (coinsOk && boosterItem != null && reward.boosterAmount > 0) {
                                    try {
                                        repo.addItemDurably(
                                            name = boosterItem,
                                            delta = reward.boosterAmount,
                                            transactionId = boosterTxId,
                                            operation = "weekly_star_chest_ad"
                                        )
                                    } catch (_: Exception) {
                                        false
                                    }
                                } else coinsOk
                                state.dailyMissionsInFlight = false
                                if (!mainActivity.isFinishing && !mainActivity.isDestroyed) {
                                    if (coinsOk && boosterOk) {
                                        state.coin = repo.getItemNum(Item.COIN)
                                        state.weeklyStarChestStatus = weeklyStore.getStatus()
                                        AnalyticsTracker.log(
                                            Event.DAILY_MISSION_CLAIMED,
                                            mapOf(
                                                Parameter.MISSION_ID to "weekly-star-chest-${reward.weekKey}",
                                                Parameter.MISSION_TYPE to "weekly_star_chest_ad",
                                                Parameter.REWARD_AMOUNT to reward.coins
                                            )
                                        )
                                        state.showReward(
                                            drawableRes = R.drawable.product_color_ball,
                                            title = "Weekly Star Chest!",
                                            amountLabel = "+${reward.coins} Bananas & 1 Color Ball",
                                            openLevelAfter = false
                                        )
                                        soundManager.playSound(MySoundEvent.PLAYER_WIN)
                                    } else {
                                        if (!coinsOk) {
                                            weeklyStore.rollbackChestClaim()
                                        } else {
                                            // Keep chest marked claimed so coins cannot be double-granted; retry only the booster.
                                            CrashReporter.recordNonFatalMessage(
                                                tag = "weekly_chest_booster_failed",
                                                message = "Weekly coins committed but booster grant failed",
                                                metadata = mapOf("item" to (boosterItem ?: "unknown"), "week" to reward.weekKey.toString())
                                            )
                                            state.coin = repo.getItemNum(Item.COIN)
                                            state.pendingRetryAction = retryBoosterOnly
                                        }
                                        state.weeklyStarChestStatus = weeklyStore.getStatus()
                                        state.showError = true
                                        soundManager.playSound(MySoundEvent.SWEEP_IN)
                                    }
                                }
                            }
                        }

                        override fun onLossReward() = Unit
                    },
                    retry
                )
            }

            override suspend fun onPurchaseProduct(
                product: ShopProductUi,
                quantity: Int,
                transactionId: String
            ): Boolean {
                val safeQty = quantity.coerceAtLeast(1)
                val totalLong = product.price.toLong() * safeQty.toLong()
                if (totalLong > Int.MAX_VALUE) return false
                val totalPrice = totalLong.toInt()
                val ok = repo.purchaseItemDurably(product.id, totalPrice, transactionId, safeQty)
                if (!ok) {
                    AnalyticsTracker.log(
                        Event.PURCHASE_FAILED,
                        mapOf(
                            Parameter.ITEM_ID to product.id,
                            Parameter.AMOUNT to totalPrice,
                        )
                    )
                    return false
                }
                val balance = repo.getItemNum(Item.COIN)
                state.coin = balance
                AnalyticsTracker.log(
                    Event.ITEM_PURCHASED,
                    mapOf(
                        Parameter.ITEM_ID to product.id,
                        Parameter.CURRENCY to "coins",
                        Parameter.AMOUNT to totalPrice,
                        Parameter.BALANCE to balance,
                    )
                )
                return true
            }

            override fun hasEnoughLives(): Boolean = livesTimer.isEnoughLives
            override fun onSavePlayerName(name: String): Boolean {
                val saved = repo.savePlayerName(name)
                if (saved) {
                    AnalyticsTracker.log(Event.PROFILE_UPDATED)
                }
                return saved
            }
            override fun onRetryCloudSignIn() = mainActivity.retryPlayGamesSignIn()
            override fun onStartGame(level: Int) {
                AnalyticsTracker.log(Event.LEVEL_SELECTED, mapOf(Parameter.LEVEL to level))
                onStartGame(level)
            }
            override fun onNavigateBackToMenu() = onNavigateBackToMenu()
        }
    }

    MapScreen(
        state = state,
        actions = actions,
        rootOverlayActive = rootOverlayActive,
        suppressAutoPrompt = suppressAutoPrompt,
        onAutoPromptConsumed = onAutoPromptConsumed,
        onActiveDialogChange = onActiveDialogChange
    )
}

@Composable
private fun GameRoute(
    mainActivity: MainActivity,
    level: Int,
    onWinHomeRequested: () -> Unit,
    onExitToMap: () -> Unit
) {
    var ready by remember(level) { mutableStateOf(false) }
    var preloadedCheckpoint by remember(level) { mutableStateOf<GameAttemptCheckpoint?>(null) }
    var preloadedLevel by remember(level) { mutableStateOf<MyLevel?>(null) }
    LaunchedEffect(level) {
        try {
            val (loadedLevel, loadedCheckpoint) = withContext(Dispatchers.IO) {
                val lv = mainActivity.levelManager.getLevel(level) as MyLevel
                val repo = mainActivity.userProfileRepository
                val saved = runCatching { repo.getActiveGameCheckpoint() }.getOrNull()
                val cp = if (saved != null && saved.level == level) {
                    val decoded = runCatching {
                        GameAttemptCheckpointCodec.decode(saved.payload, level)
                    }.getOrNull()
                    if (decoded == null || decoded.moves <= 0) {
                        repo.invalidateAndQueueCheckpointClear()
                        null
                    } else {
                        decoded
                    }
                } else {
                    if (saved != null) {
                        repo.invalidateAndQueueCheckpointClear()
                    }
                    null
                }
                lv to cp
            }
            preloadedLevel = loadedLevel
            preloadedCheckpoint = loadedCheckpoint
            ready = true
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: RuntimeException) {
            com.ravlal.monkeypop.services.diagnostics.CrashReporter.recordNonFatal(
                "game_level_preload_failed",
                error,
                mapOf("level" to level.toString())
            )
            Toast.makeText(
                mainActivity,
                mainActivity.getString(R.string.txt_level_load_failed_toast),
                Toast.LENGTH_LONG
            ).show()
            onExitToMap()
        }
    }
    if (!ready) return
    var sessionKey by remember(level) { mutableIntStateOf(0) }
    androidx.compose.runtime.key(sessionKey) {
        GameRouteContent(
            mainActivity = mainActivity,
            level = level,
            preloadedLevel = preloadedLevel,
            preloadedCheckpoint = if (sessionKey == 0) preloadedCheckpoint else null,
            onWinHomeRequested = onWinHomeRequested,
            onExitToMap = onExitToMap,
            onRestart = { sessionKey += 1 }
        )
    }
}

@Composable
private fun GameRouteContent(
    mainActivity: MainActivity,
    level: Int,
    preloadedLevel: MyLevel?,
    preloadedCheckpoint: GameAttemptCheckpoint?,
    onWinHomeRequested: () -> Unit,
    onExitToMap: () -> Unit,
    onRestart: () -> Unit
) {
    val hudState = remember(level) {
        GameHudState(initialLevel = level).also { hud ->
            hud.hapticsEnabled = mainActivity.userProfileRepository.isHapticsEnabled
            if (preloadedCheckpoint != null) {
                hud.moves = preloadedCheckpoint.moves
                hud.score = preloadedCheckpoint.score
                hud.updateMoves(preloadedCheckpoint.moves)
                hud.updateScore(preloadedCheckpoint.score)
                val levelType = preloadedLevel?.mLevelType
                hud.keysRemaining = if (levelType == com.ravlal.monkeypop.game.level.LevelType.KEY_COLLECTION) {
                    preloadedCheckpoint.board.keysRemaining
                } else {
                    -1
                }
                if (preloadedLevel != null && levelType?.isCollect == true) {
                    hud.targetDrawableRes = R.drawable.banana
                    hud.targetText = "${preloadedCheckpoint.collected.coerceIn(0, preloadedLevel.mTarget)}/${preloadedLevel.mTarget}"
                }
                hud.showBoosterBar = true
                hud.showMoves = true
            }
        }
    }
    val gameRef = remember(level) { mutableStateOf<MyGame?>(null) }
    val soundManager = remember(mainActivity) { mainActivity.soundManager as MySoundManager }
    var leavingSession by remember(level) { mutableStateOf(false) }
    var gameLoadFailed by remember(level) { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, level) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> gameRef.value?.pauseForBackground()
                Lifecycle.Event.ON_RESUME -> gameRef.value?.resumeFromBackground()
                else -> Unit
            }
        }
        val interrupt: () -> Unit = {
            val game = gameRef.value
            if (!leavingSession) game?.pauseForInterruption()
        }
        mainActivity.onGameplayInterruption = interrupt
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            if (mainActivity.onGameplayInterruption === interrupt) mainActivity.onGameplayInterruption = null
            lifecycleOwner.lifecycle.removeObserver(observer)
            gameRef.value?.stopOnce()
            gameRef.value = null
            mainActivity.requestCloudSync()
        }
    }

    val actions = remember(mainActivity, level, hudState, preloadedCheckpoint, onExitToMap, onRestart) {
        object : GameScreenActions {
            override fun onGameViewReady(gameView: GameView) {
                if (gameRef.value != null || gameLoadFailed || leavingSession) return
                try {
                    val game = MyGame(
                        mainActivity,
                        gameView,
                        level,
                        hudState,
                        onExitToMap,
                        preloadedCheckpoint
                    )
                    gameRef.value = game
                    game.start()
                    if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        game.pauseForBackground()
                    }
                } catch (exception: RuntimeException) {
                    gameLoadFailed = true
                    com.ravlal.monkeypop.services.diagnostics.CrashReporter.recordNonFatal(
                        "game_view_init_failed",
                        exception,
                        mapOf("level" to level.toString())
                    )
                    Toast.makeText(
                        mainActivity,
                        mainActivity.getString(R.string.txt_level_view_failed_toast),
                        Toast.LENGTH_LONG
                    ).show()
                    onExitToMap()
                }
            }

            private var quitOpenedFromBack = false

            override fun onBackClick() {
                if (leavingSession || hudState.showQuitConfirm) return
                val isPlaying = gameRef.value?.gameController?.playing == true
                if (!hudState.showPause && isPlaying) {
                    quitOpenedFromBack = true
                    soundManager.playSound(MySoundEvent.BUTTON_CLICK)
                    gameRef.value?.pause()
                    hudState.showQuitConfirm = true
                } else if (hudState.showPause && !hudState.requiresResumeTap) {
                    quitOpenedFromBack = false
                    soundManager.playSound(MySoundEvent.BUTTON_CLICK)
                    hudState.showQuitConfirm = true
                }
            }

            override fun onPauseClick() {
                if (leavingSession || hudState.showPause || gameRef.value?.gameController?.playing != true) return
                quitOpenedFromBack = false
                AnalyticsTracker.log(Event.LEVEL_PAUSED, mapOf(Parameter.LEVEL to level))
                soundManager.playSound(MySoundEvent.BUTTON_CLICK)
                gameRef.value?.pause()
            }

            override fun onResumeGame() {
                if (leavingSession || !hudState.showPause || hudState.showQuitConfirm) return
                quitOpenedFromBack = false
                AnalyticsTracker.log(Event.LEVEL_RESUMED, mapOf(Parameter.LEVEL to level))
                soundManager.playSound(MySoundEvent.BUTTON_CLICK)
                gameRef.value?.resumeFromDialog()
            }

            override fun onQuitGame() {
                if (leavingSession || !hudState.showQuitConfirm) return
                leavingSession = true
                quitOpenedFromBack = false
                AnalyticsTracker.log(Event.LEVEL_QUIT, mapOf(Parameter.LEVEL to level))
                soundManager.playSound(MySoundEvent.BUTTON_CLICK)
                hudState.showQuitConfirm = false
                gameRef.value?.quitToMap()
            }

            override fun onQuitRequest() {
                if (leavingSession || !hudState.showPause) return
                quitOpenedFromBack = false
                soundManager.playSound(MySoundEvent.BUTTON_CLICK)
                hudState.showQuitConfirm = true
            }

            override fun onQuitCancel() {
                soundManager.playSound(MySoundEvent.BUTTON_CLICK)
                hudState.showQuitConfirm = false
                if (quitOpenedFromBack) {
                    quitOpenedFromBack = false
                    gameRef.value?.resumeFromDialog()
                }
            }

            override fun onRestartGame() {
                if (leavingSession || (!hudState.showPause && !hudState.showLoss)) return
                leavingSession = true
                quitOpenedFromBack = false
                AnalyticsTracker.log(Event.LEVEL_REPLAYED, mapOf(Parameter.LEVEL to level))
                gameRef.value?.gameController?.discardCheckpoint()
                soundManager.playSound(MySoundEvent.BUTTON_CLICK)
                hudState.showQuitConfirm = false
                hudState.showPause = false
                hudState.showLoss = false
                gameRef.value?.stopOnce()
                onRestart()
            }

            override fun onSwitchBubble() {
                gameRef.value?.inputController?.switchBubble()
            }

            override fun onBoosterClick(booster: ActiveBooster) {
                soundManager.playSound(MySoundEvent.BUTTON_CLICK)
                val game = gameRef.value ?: return
                game.inputController.submitCommand {
                    game.gameController.boosterManager.toggleBooster(booster)
                }
            }

            override fun onToggleMusic() {
                soundManager.switchMusicState()
                val enabled = soundManager.musicState
                hudState.musicEnabled = enabled
                mainActivity.userProfileRepository.isMusicEnabled = enabled
                mainActivity.refreshAudioFocus()
                AnalyticsTracker.log(
                    Event.SETTING_CHANGED,
                    mapOf(Parameter.SETTING_NAME to "music", Parameter.SETTING_VALUE to enabled)
                )
            }

            override fun onToggleSound() {
                soundManager.switchSoundState()
                val enabled = soundManager.soundState
                hudState.soundEnabled = enabled
                mainActivity.userProfileRepository.isSoundEnabled = enabled
                mainActivity.refreshAudioFocus()
                AnalyticsTracker.log(
                    Event.SETTING_CHANGED,
                    mapOf(Parameter.SETTING_NAME to "sound", Parameter.SETTING_VALUE to enabled)
                )
            }

            override fun onToggleHaptics() {
                val enabled = !mainActivity.userProfileRepository.isHapticsEnabled
                mainActivity.userProfileRepository.isHapticsEnabled = enabled
                hudState.hapticsEnabled = enabled
                if (enabled) com.ravlal.monkeypop.services.haptics.GameHaptics.tick(mainActivity)
                AnalyticsTracker.log(
                    Event.SETTING_CHANGED,
                    mapOf(Parameter.SETTING_NAME to "haptics", Parameter.SETTING_VALUE to enabled)
                )
            }

            override fun onStartDialogShown() {
                gameRef.value?.gameController?.onStartDialogShown()
            }

            override fun onStartDialogDismissed() {
                gameRef.value?.gameController?.onStartDialogDismissed()
            }

            override fun onTutorialPlayClick() {
                gameRef.value?.gameController?.onTutorialPlayClick()
            }

            override fun onExtraMoveBuyWithCoins() {
                if (!leavingSession) gameRef.value?.gameController?.onExtraMoveBuyWithCoins()
            }

            override fun onExtraMoveWatchAd() {
                gameRef.value?.gameController?.onExtraMoveWatchAd()
            }

            override fun onExtraMoveQuit() {
                gameRef.value?.gameController?.onExtraMoveQuit()
            }

            override fun onRetryAd() {
                gameRef.value?.gameController?.onRetryAd()
            }

            override fun onErrorQuit() {
                gameRef.value?.gameController?.onErrorQuit()
            }

            override fun onWinStarPop() {
                soundManager.playSound(MySoundEvent.ADD_STAR)
            }

            override fun onWinScoreStart() {
                soundManager.playSound(MySoundEvent.CALCULATE_SCORE)
            }

            override fun onWinBonusAdClick() {
                if (leavingSession || hudState.winDialog == null) return
                gameRef.value?.gameController?.onWinBonusAdClick()
            }

            override fun onWinNext() {
                if (leavingSession || hudState.winDialog == null) return
                leavingSession = true
                soundManager.stopScoreSound()
                AnalyticsTracker.log(Event.LEVEL_NEXT_CLICKED, mapOf(Parameter.LEVEL to level))
                gameRef.value?.gameController?.onWinNext()
            }

            override fun onWinHome() {
                if (leavingSession || hudState.winDialog == null) return
                leavingSession = true
                soundManager.stopScoreSound()
                onWinHomeRequested()
                gameRef.value?.gameController?.onWinNext()
            }

            override fun onWinSaveRetry() {
                if (leavingSession || !hudState.showWinSaveFailed) return
                gameRef.value?.gameController?.onWinSaveRetry()
            }

            override fun onWinSaveExit() {
                if (leavingSession || !hudState.showWinSaveFailed) return
                leavingSession = true
                gameRef.value?.gameController?.onWinSaveExit()
            }

            override fun onLossDialogShown() {
                gameRef.value?.gameController?.onLossDialogShown()
            }

            override fun onLossDialogDismissed() {
                if (leavingSession || !hudState.showLoss) return
                leavingSession = true
                gameRef.value?.gameController?.onLossDialogDismissed()
            }
        }
    }

    GameScreen(state = hudState, actions = actions)
}
