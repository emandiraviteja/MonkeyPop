package com.ravlal.monkeypop.ui.screens

import android.Manifest
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.ravlal.monkeypop.services.notifications.SmartNotificationScheduler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.sp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.ui.compactCount
import com.ravlal.monkeypop.ui.components.rememberIsNight
import com.ravlal.monkeypop.ui.components.BannerAd
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.repository.OneShotTokenGate
import com.ravlal.monkeypop.data.repository.WeeklyStarChestPolicy
import com.ravlal.monkeypop.ui.components.BounceImageButton
import com.ravlal.monkeypop.ui.components.JungleBackButton
import com.ravlal.monkeypop.ui.components.SampledImage
import android.graphics.Bitmap
import com.ravlal.monkeypop.data.repository.DailyLoginPolicy
import com.ravlal.monkeypop.data.repository.DailyMissionPolicy
import com.ravlal.monkeypop.services.ads.findActivity
import com.ravlal.monkeypop.services.cloud.PlayGamesStats
import com.ravlal.monkeypop.data.repository.WheelDailyPolicy
import com.ravlal.monkeypop.data.repository.WheelSpinClaimResult
import com.ravlal.monkeypop.data.repository.WheelStatus
import com.ravlal.monkeypop.game.mission.DailyMissionGenerator
import com.ravlal.monkeypop.ui.components.LocalReduceMotionEnabled
import com.ravlal.monkeypop.ui.dialogs.AdCoinDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.ConfirmDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.DailyLoginDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.DailyMissionsDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.ErrorDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.JungleButtonStyle
import com.ravlal.monkeypop.ui.dialogs.JunglePillFace
import com.ravlal.monkeypop.ui.dialogs.OutlinedBalooText
import com.ravlal.monkeypop.ui.dialogs.LevelDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.NewBoosterDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.PlayerNameDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.SettingDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.ShopDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.ShopProductUi
import com.ravlal.monkeypop.ui.dialogs.TrophyTabIcon
import com.ravlal.monkeypop.ui.dialogs.WheelDialogOverlay
import com.ravlal.monkeypop.ui.theme.Brown
import com.ravlal.monkeypop.ui.theme.MonkeyPopTheme
import com.ravlal.monkeypop.ui.theme.White
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import java.util.Calendar
import java.util.TimeZone

const val MAP_TOTAL_LEVELS = UserProfileEntity.TOTAL_LEVELS

private fun currentLocalEpochDay(): Long {
    val local = Calendar.getInstance()
    val utcMidnight = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }
    return Math.floorDiv(utcMidnight.timeInMillis, 86_400_000L)
}

data class LevelDialogData(
    val level: Int,
    val stars: Int,
    @StringRes val targetTextRes: Int,
    @DrawableRes val monkeyRes: Int
)

/** Observable state pushed from MapFragment into Compose. */
class MapScreenState(
    initialLevelStars: Map<Int, Int>,
    initialCurrentLevel: Int = (initialLevelStars.keys.maxOrNull() ?: 0) + 1,
    initialCoin: Int,
    initialLives: Int,
    initialLivesTime: String,
    initialLivesFull: Boolean,
    initialWheelReady: Boolean,
    initialPlayerName: String,
    val products: List<ShopProductUi>
) {
    var playerName by mutableStateOf(initialPlayerName)
    var levelStars by mutableStateOf(initialLevelStars)
    var completedLevels by mutableIntStateOf(0)
    var totalStars by mutableIntStateOf(0)
    var threeStarLevels by mutableIntStateOf(0)
    var currentLevel by mutableIntStateOf(initialCurrentLevel)
    var coin by mutableIntStateOf(initialCoin)
    var lives by mutableIntStateOf(initialLives)
    var livesTimeText by mutableStateOf(initialLivesTime)
    var livesFull by mutableStateOf(initialLivesFull)
    var wheelReady by mutableStateOf(initialWheelReady)
    var wheelStatus by mutableStateOf(
        WheelStatus(
            effectiveToday = 1L,
            freeSpinAvailable = initialWheelReady,
            adSpinsUsedToday = 0,
            maxAdSpinsPerDay = WheelDailyPolicy.MAX_AD_SPINS_PER_DAY,
            millisUntilReset = 0L
        )
    )

    // Dialog states
    var showSettings by mutableStateOf(false)
    var showPlayerName by mutableStateOf(false)
    var resettingTestProgress by mutableStateOf(false)
    var showShop by mutableStateOf(false)
    var showWheel by mutableStateOf(false)
    var showDailyLogin by mutableStateOf(false)
    var dailyLoginInFlight by mutableStateOf(false)
    var dailyLoginStatus by mutableStateOf(
        DailyLoginPolicy.evaluate(UserProfileEntity(), System.currentTimeMillis())
    )
    var showDailyMissions by mutableStateOf(false)
    var dailyMissionsInFlight by mutableStateOf(false)
    var dailyMissionStatus by mutableStateOf(
        DailyMissionPolicy.evaluate(
            effectiveDay = DailyMissionPolicy.effectiveDay(System.currentTimeMillis(), 0L),
            progressById = emptyMap(),
            claimedIds = emptySet(),
            chestClaimed = false,
            nowMillis = System.currentTimeMillis()
        )
    )
    var weeklyStarChestStatus by mutableStateOf(
        WeeklyStarChestPolicy.evaluate(
            storedWeekKey = 0L,
            storedStars = 0,
            storedClaimed = false,
            lastSeenWeekKey = 0L,
            nowMillis = System.currentTimeMillis()
        )
    )
    var wheelOpenLevelAfterPrize by mutableStateOf(false)
    var wheelSpinToken by mutableIntStateOf(0)
    internal val wheelAwardGate = OneShotTokenGate()
    var wheelTargetDegree by mutableIntStateOf(0)
    var preparedWheelPrizeRes by mutableIntStateOf(0)
    var wheelSpinPending by mutableStateOf(false)
    var levelDialog by mutableStateOf<LevelDialogData?>(null)
    var confirmProduct by mutableStateOf<ShopProductUi?>(null)
    var purchaseInFlight by mutableStateOf(false)
    var pendingPurchaseTransactionId by mutableStateOf<String?>(null)
    var newBoosterRes by mutableStateOf<Int?>(null)
    var newBoosterTitle by mutableStateOf<String?>(null)
    var newBoosterAmountLabel by mutableStateOf<String?>(null)
    var showLevelAfterNewBooster by mutableStateOf(false)
    var showAdCoin by mutableStateOf(false)
    var showError by mutableStateOf(false)
    var cloudSignInFailed by mutableStateOf(false)
    var profileNameSet by mutableStateOf(false)
    var gamerDisplayName by mutableStateOf<String?>(null)
    var gamerAvatarBitmap by mutableStateOf<Bitmap?>(null)
    var pendingRetryAction by mutableStateOf<(() -> Unit)?>(null)

    val hasActiveDialog: Boolean
        get() = showSettings ||
            showPlayerName ||
            showShop ||
            showWheel ||
            showDailyLogin ||
            showDailyMissions ||
            levelDialog != null ||
            confirmProduct != null ||
            newBoosterRes != null ||
            showAdCoin ||
            showError

    fun showReward(
        @DrawableRes drawableRes: Int,
        title: String? = null,
        amountLabel: String? = null,
        openLevelAfter: Boolean = false
    ) {
        newBoosterTitle = title
        newBoosterAmountLabel = amountLabel
        showLevelAfterNewBooster = openLevelAfter
        newBoosterRes = drawableRes
    }

    fun clearReward() {
        newBoosterRes = null
        newBoosterTitle = null
        newBoosterAmountLabel = null
        showLevelAfterNewBooster = false
    }
}

interface MapScreenActions {
    suspend fun getLevelStars(first: Int, last: Int): Map<Int, Int> = emptyMap()
    fun canResetTestProgress(): Boolean = false
    fun onResetTestProgress() {}
    fun onSavePlayerName(name: String): Boolean = false
    fun getMusicEnabled(): Boolean
    fun getSoundEnabled(): Boolean
    fun getHapticsEnabled(): Boolean
    fun getReducedMotionEnabled(): Boolean
    fun getColorAssistEnabled(): Boolean
    fun getHintEnabled(): Boolean
    fun onToggleMusic(): Boolean
    fun onToggleSound(): Boolean
    fun onToggleHaptics(): Boolean
    fun onToggleReducedMotion(): Boolean
    fun onToggleColorAssist(): Boolean
    fun onToggleHint(): Boolean
    fun getNotificationsEnabled(): Boolean = false
    fun onSetNotificationsEnabled(enabled: Boolean): Boolean = enabled
    fun onButtonClick()
    fun onDialogShow()
    fun onDialogDismiss()
    fun onWheelSpinSound()
    fun onPlayWinSound()
    suspend fun getLevelDialogData(level: Int): LevelDialogData?
    fun isWheelReady(): Boolean
    fun onRefreshWheelStatus() {}
    suspend fun onWheelSpinReward(degreeMod360: Int, transactionId: String, freeSpin: Boolean): Pair<WheelSpinClaimResult, Int> // durably grants and returns (result, drawableResId)
    fun onRequestWheelAd()
    fun onRequestCoinAd()
    fun onRequestLivesAd()
    fun onRefreshDailyLogin() {}
    fun onClaimDailyLoginToday() {}
    fun onRequestDailyLogin2xAd() {}
    fun onRequestDailyLoginRecoverAd(dayIndex: Int) {}
    fun onRefreshDailyMissions() {}
    fun onClaimDailyMission(missionId: String) {}
    fun onClaimDailyMissionChest() {}
    fun onClaimDailyMissionChestBoosterAd() {}
    fun onClaimWeeklyStarChest() {}
    fun onClaimWeeklyStarChestBoosterAd() {}
    fun onRetryCloudSignIn() {}
    suspend fun onPurchaseProduct(product: ShopProductUi, quantity: Int = 1, transactionId: String): Boolean // false if insufficient coins or persistence failed
    fun hasEnoughLives(): Boolean
    fun onStartGame(level: Int)
    fun onNavigateBackToMenu()
}

// Bottom to top in the 941 x 1672 uniform wide-road artwork (FillBounds keeps exact ratios on all screens).
private val scenicRoad = listOf(
    315 to 1430, 495 to 1310, 643 to 1190, 502 to 1085, 356 to 975,
    518 to 855, 651 to 740, 464 to 630, 335 to 530, 576 to 410
)
private val levelsPerPage = LevelMapPaging.LEVELS_PER_PAGE

// All 5 cliff ledge surface centers (x, y of grass top in 941 x 1672 artwork).
private val LEDGE_WHEEL = 113f to 492f
private val LEDGE_LEADERBOARD = 118f to 722f
private val LEDGE_SHOP = 798f to 382f
private val LEDGE_DAILY_LOGIN = 800f to 582f
private val LEDGE_MISSIONS = 804f to 842f

@Suppress("UNUSED_PARAMETER")
private fun roadCenters(heightToWidth: Float): List<Pair<Float, Float>> =
    scenicRoad.map { (x, y) -> x.toFloat() to y.toFloat() }

// Visual center of the 3D disc inside btn_level.png / btn_level_lock.png (400x400)
private const val LEVEL_DISC_CENTER_X = 0.499f
private const val LEVEL_DISC_CENTER_Y = 0.5625f
private const val LEVEL_FACE_CENTER_Y_OFFSET = -0.025f
private const val LEVEL_BTN_MAP_WIDTH_FRACTION = 0.140f

@Composable
fun MapScreen(
    state: MapScreenState,
    actions: MapScreenActions,
    onBackActionReady: ((() -> Unit) -> Unit)? = null,
    rootOverlayActive: Boolean = false,
    suppressAutoPrompt: Boolean = false,
    onAutoPromptConsumed: () -> Unit = {},
    onActiveDialogChange: (Boolean) -> Unit = {}
) {
    val dimens = MonkeyPopTheme.dimens
    val debugLevels = com.ravlal.monkeypop.BuildConfig.DEBUG &&
        !com.ravlal.monkeypop.BuildConfig.RELEASE_LIKE_TEST
    val missionEpochDay = remember { currentLocalEpochDay() }
    val dailyMissions = remember(missionEpochDay) { DailyMissionGenerator.generate(missionEpochDay) }
    var showLevelJump by remember { mutableStateOf(false) }
    var jumpText by remember { mutableStateOf("") }
    var musicEnabled by remember { mutableStateOf(actions.getMusicEnabled()) }
    var soundEnabled by remember { mutableStateOf(actions.getSoundEnabled()) }
    var hapticsEnabled by remember { mutableStateOf(actions.getHapticsEnabled()) }
    var reducedMotionEnabled by remember { mutableStateOf(actions.getReducedMotionEnabled()) }
    var colorAssistEnabled by remember { mutableStateOf(actions.getColorAssistEnabled()) }
    var hintEnabled by remember { mutableStateOf(actions.getHintEnabled()) }
    var notificationsEnabled by remember { mutableStateOf(actions.getNotificationsEnabled()) }
    val mapContext = androidx.compose.ui.platform.LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsEnabled = actions.onSetNotificationsEnabled(granted)
        if (!granted) {
            Toast.makeText(
                mapContext,
                "Reminders off — allow notifications in system Settings anytime.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    LaunchedEffect(state.showSettings) {
        if (state.showSettings) {
            notificationsEnabled = actions.getNotificationsEnabled()
        }
    }

    val scope = rememberCoroutineScope()

    LaunchedEffect(debugLevels, missionEpochDay) {
        if (debugLevels) {
            Log.i("DailyMissionPreview", "Generated ${dailyMissions.size} missions for day=$missionEpochDay")
            dailyMissions.forEachIndexed { index, mission ->
                Log.i(
                    "DailyMissionPreview",
                    "${index + 1}. ${mission.kind} target=${mission.target}" +
                        (mission.color?.let { " color=$it" } ?: "")
                )
            }
        }
    }

    var dialogRequest by remember { mutableStateOf<Job?>(null) }
    val anyMapDialogOpen = state.hasActiveDialog || showLevelJump
    LaunchedEffect(anyMapDialogOpen) {
        onActiveDialogChange(anyMapDialogOpen)
    }
    val canOpenHudDialog = !anyMapDialogOpen && !rootOverlayActive
    val openLevelDialog: (Int) -> Unit = remember(state, actions, scope, rootOverlayActive) {
        { level ->
            if (level in 1..MAP_TOTAL_LEVELS && !state.hasActiveDialog && !showLevelJump && !rootOverlayActive) {
                dialogRequest?.cancel()
                dialogRequest = scope.launch {
                    actions.getLevelDialogData(level)?.let {
                        if (!state.hasActiveDialog && !showLevelJump && !rootOverlayActive) {
                            state.levelDialog = it
                            actions.onDialogShow()
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(
        state.dailyLoginStatus.canClaimToday,
        state.dailyLoginStatus.effectiveToday,
        state.dailyLoginStatus.millisUntilNextUnlock
    ) {
        if (state.dailyLoginStatus.canClaimToday) return@LaunchedEffect
        val waitMs = state.dailyLoginStatus.millisUntilNextUnlock.coerceAtLeast(1_000L)
        delay(waitMs.milliseconds)
        actions.onRefreshDailyLogin()
    }

    var navigatingBack by remember { mutableStateOf(false) }
    val handleBack: () -> Unit = {
        when {
            showLevelJump -> showLevelJump = false
            state.resettingTestProgress -> Unit
            state.showError -> {
                state.showError = false
                state.pendingRetryAction = null
                state.pendingPurchaseTransactionId = null
                actions.onDialogDismiss()
            }
            state.newBoosterRes != null -> { state.clearReward(); actions.onDialogDismiss() }
            state.confirmProduct != null -> {
                if (!state.purchaseInFlight) {
                    state.confirmProduct = null
                    state.pendingPurchaseTransactionId = null
                    actions.onDialogDismiss()
                }
            }
            state.showAdCoin -> { state.showAdCoin = false; actions.onDialogDismiss() }
            state.showShop -> { state.showShop = false; actions.onDialogDismiss() }
            state.showDailyLogin -> { state.showDailyLogin = false; actions.onDialogDismiss() }
            state.showDailyMissions -> { state.showDailyMissions = false; actions.onDialogDismiss() }
            state.showWheel -> {
                if (!state.wheelSpinPending) {
                    state.showWheel = false
                    actions.onDialogDismiss()
                }
            }
            state.levelDialog != null -> { state.levelDialog = null; actions.onDialogDismiss() }
            state.showSettings -> { state.showSettings = false; actions.onDialogDismiss() }
            state.showPlayerName -> {
                if (!state.resettingTestProgress) {
                    state.showPlayerName = false
                    actions.onDialogDismiss()
                }
            }
            !navigatingBack -> {
                navigatingBack = true
                actions.onButtonClick()
                actions.onNavigateBackToMenu()
            }
        }
    }

    fun completeShopPurchase(product: ShopProductUi, quantity: Int, transactionId: String) {
        if (state.purchaseInFlight) return
        val safeQty = quantity.coerceAtLeast(1)
        val totalCost = product.price.toLong() * safeQty.toLong()
        state.purchaseInFlight = true
        scope.launch {
            val purchased = actions.onPurchaseProduct(product, safeQty, transactionId)
            state.purchaseInFlight = false
            state.confirmProduct = null
            if (purchased) {
                state.pendingPurchaseTransactionId = null
                state.showReward(
                    drawableRes = product.imageRes,
                    amountLabel = if (safeQty > 1) "×$safeQty" else null
                )
                actions.onPlayWinSound()
            } else if (state.coin.toLong() >= totalCost) {
                // Retry the same receipt ID: an interrupted response must never charge twice.
                state.pendingRetryAction = { completeShopPurchase(product, safeQty, transactionId) }
                state.showError = true
                actions.onDialogShow()
            } else {
                state.pendingPurchaseTransactionId = null
                state.showAdCoin = true
                actions.onDialogShow()
            }
        }
    }

    fun startFreeWheelSpin(targetDegree: Int, transactionId: String) {
        if (state.wheelSpinPending) return
        actions.onRefreshWheelStatus()
        if (!state.wheelStatus.freeSpinAvailable) return
        state.wheelSpinPending = true
        scope.launch {
            val (outcome, prizeRes) = actions.onWheelSpinReward(targetDegree % 360, transactionId, freeSpin = true)
            state.wheelSpinPending = false
            actions.onRefreshWheelStatus()
            when (outcome) {
                WheelSpinClaimResult.COMMITTED -> {
                    if (prizeRes != 0) {
                        if (state.showWheel) {
                            state.preparedWheelPrizeRes = prizeRes
                            state.wheelTargetDegree = targetDegree
                            state.wheelSpinToken++
                        } else {
                            // Player closed wheel while commit finished: still celebrate the reward.
                            val seg = com.ravlal.monkeypop.shop.PrizeManager.segmentForDegree(targetDegree)
                            state.showReward(
                                drawableRes = prizeRes,
                                title = "Wheel Prize!",
                                amountLabel = seg.rewardLabel,
                                openLevelAfter = false
                            )
                            actions.onPlayWinSound()
                        }
                    }
                }
                WheelSpinClaimResult.INELIGIBLE -> Unit
                WheelSpinClaimResult.RETRYABLE_FAILURE -> {
                    state.pendingRetryAction = { startFreeWheelSpin(targetDegree, transactionId) }
                    state.showError = true
                    actions.onDialogShow()
                }
            }
        }
    }

    LaunchedEffect(onBackActionReady) {
        onBackActionReady?.invoke(handleBack)
    }

    BackHandler(enabled = true) {
        handleBack()
    }

    val unlockedPage = LevelMapPaging.pageFor(state.currentLevel)
    val maxPage = LevelMapPaging.maxPage(state.currentLevel, debugLevels)
    var savedUnlockedPage by rememberSaveable { mutableIntStateOf(unlockedPage) }
    var savedPage by rememberSaveable { mutableIntStateOf(unlockedPage) }
    val page = LevelMapPaging.resolvePage(
        savedPage = savedPage,
        savedUnlockedPage = savedUnlockedPage,
        currentUnlockedPage = unlockedPage,
        maxPage = maxPage
    )
    SideEffect {
        if (savedPage != page) savedPage = page
        if (savedUnlockedPage != unlockedPage) savedUnlockedPage = unlockedPage
    }
    val pageRange = LevelMapPaging.range(page)
    val firstLevel = pageRange.first
    LaunchedEffect(firstLevel, state.currentLevel, state.completedLevels) {
        state.levelStars = actions.getLevelStars(firstLevel, firstLevel + levelsPerPage - 1)
    }

    // Match original 1200ms auto-prompt: Daily Wheel if ready, else current level dialog
    LaunchedEffect(Unit) {
        delay(1200L)
        if (suppressAutoPrompt) {
            onAutoPromptConsumed()
            return@LaunchedEffect
        }
        val anyOpen = state.hasActiveDialog || showLevelJump || rootOverlayActive
        if (!anyOpen && savedPage == LevelMapPaging.pageFor(state.currentLevel)) {
            val isLastLevelCleared = state.currentLevel >= MAP_TOTAL_LEVELS &&
                state.levelStars.containsKey(MAP_TOTAL_LEVELS)
            if (actions.isWheelReady()) {
                actions.onRefreshWheelStatus()
                state.wheelOpenLevelAfterPrize = !isLastLevelCleared
                state.showWheel = true
                actions.onDialogShow()
            } else if (!isLastLevelCleared) {
                openLevelDialog(state.currentLevel)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF81C784))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                SampledImage(
                    drawableRes = if (rememberIsNight()) R.drawable.map_fullscreen_night else R.drawable.map_fullscreen_day,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    useRgb565 = true,
                    modifier = Modifier.fillMaxSize()
                )
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = androidx.compose.ui.AbsoluteAlignment.TopLeft
                ) {
                    val button = minOf(maxWidth * LEVEL_BTN_MAP_WIDTH_FRACTION, maxHeight * 0.092f, 76.dp)
                    val target = button.coerceAtLeast(dimens.button.minTouchTarget)
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val anchorX = with(density) { target.toPx() / 2 + button.toPx() * (LEVEL_DISC_CENTER_X - 0.5f) }
                    val anchorY = with(density) { target.toPx() / 2 + button.toPx() * (LEVEL_DISC_CENTER_Y - 0.5f) }
                    val widthPx = constraints.maxWidth
                    val heightPx = constraints.maxHeight
                    val centers = remember(widthPx, heightPx) {
                        roadCenters(heightPx.toFloat() / widthPx.coerceAtLeast(1))
                    }
                    centers.forEachIndexed { index, (x, y) ->
                        val level = firstLevel + index
                        if (level > MAP_TOTAL_LEVELS) return@forEachIndexed
                        val stars = state.levelStars[level] ?: 0
                        val current = level == state.currentLevel
                        val selectLevel = remember(level, actions, openLevelDialog) {
                            {
                                actions.onButtonClick()
                                openLevelDialog(level)
                            }
                        }
                        if (current) {
                            val marker = button * 0.92f
                            CurrentLevelMonkey(
                                level = level,
                                onClick = selectLevel,
                                modifier = Modifier.absoluteOffset {
                                    IntOffset(
                                        (widthPx * (x / 941f) - anchorX + (target.toPx() - marker.toPx()) / 2).roundToInt(),
                                        (heightPx * (y / 1672f) - anchorY - marker.toPx() * 0.78f).roundToInt()
                                    )
                                }.size(marker)
                            )
                        }
                        MapLevelButton(
                            level = level,
                            unlocked = LevelMapPaging.isUnlocked(level, state.currentLevel, debugLevels),
                            stars = stars,
                            btnSize = button,
                            touchBoxSize = target,
                            starWidth = button * 0.8f,
                            onClick = selectLevel,
                            modifier = Modifier.absoluteOffset {
                                IntOffset(
                                    (widthPx * (x / 941f) - anchorX).roundToInt(),
                                    (heightPx * (y / 1672f) - anchorY).roundToInt()
                                )
                            }
                        )
                    }
                }

                MapPageSelector(
                    firstLevel = firstLevel,
                    canGoBack = page > 0,
                    canGoForward = page < maxPage,
                    onJump = if (debugLevels) ({ showLevelJump = true }) else null,
                    onStep = { step ->
                        actions.onButtonClick()
                        savedPage = (page + step).coerceIn(0, maxPage)
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .padding(horizontal = dimens.button.wheel + dimens.spacing.sm * 2,
                            vertical = dimens.spacing.sm)
                )

                // Anchor all 5 interactive HUD buttons directly onto the 5 flat grassy cliff ledges (941 x 1672).
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = androidx.compose.ui.AbsoluteAlignment.TopLeft
                ) {
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val widthPx = constraints.maxWidth.toFloat()
                    val heightPx = constraints.maxHeight.toFloat()
                    val ledgeBtnDp = minOf(maxWidth * 0.215f, maxHeight * 0.11f, dimens.button.wheel * 1.08f)
                    val ledgeBtnPx = with(density) { ledgeBtnDp.toPx() }
                    fun ledgeOffset(anchor: Pair<Float, Float>, sinkFraction: Float = 0.88f): IntOffset = IntOffset(
                        (widthPx * (anchor.first / 941f) - ledgeBtnPx / 2f).roundToInt(),
                        (heightPx * (anchor.second / 1672f) - ledgeBtnPx * sinkFraction).roundToInt()
                    )

                    BounceImageButton(
                        drawableRes = R.drawable.btn_wheel,
                        contentDescription = "Daily wheel",
                        enablePulse = state.wheelReady,
                        onClick = {
                            if (!canOpenHudDialog) return@BounceImageButton
                            actions.onButtonClick()
                            actions.onRefreshWheelStatus()
                            state.wheelOpenLevelAfterPrize = false
                            state.showWheel = true
                            actions.onDialogShow()
                        },
                        modifier = Modifier
                            .absoluteOffset { ledgeOffset(LEDGE_WHEEL, sinkFraction = 0.88f) }
                            .size(ledgeBtnDp)
                    )
                    BounceImageButton(
                        drawableRes = R.drawable.btn_leaderboard,
                        contentDescription = "High Scores",
                        onClick = {
                            if (!canOpenHudDialog) return@BounceImageButton
                            actions.onButtonClick()
                            val activity = mapContext.findActivity()
                            if (activity != null) {
                                PlayGamesStats.openLeaderboard(activity)
                            } else {
                                Toast.makeText(mapContext, "High Scores unavailable", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            // Compensate for 1312x1199 Fit letterbox so base sits flush on grass ledge.
                            .absoluteOffset { ledgeOffset(LEDGE_LEADERBOARD, sinkFraction = 0.83f) }
                            .size(ledgeBtnDp)
                    )
                    BounceImageButton(
                        drawableRes = R.drawable.btn_shop,
                        contentDescription = "Shop",
                        onClick = {
                            if (!canOpenHudDialog) return@BounceImageButton
                            actions.onButtonClick()
                            state.showShop = true
                            actions.onDialogShow()
                        },
                        modifier = Modifier
                            .absoluteOffset { ledgeOffset(LEDGE_SHOP, sinkFraction = 0.88f) }
                            .size(ledgeBtnDp)
                    )
                    Box(
                        modifier = Modifier
                            // Compensate for 1278x1230 Fit letterbox + bottom margin so base sits flush on grass ledge.
                            .absoluteOffset { ledgeOffset(LEDGE_DAILY_LOGIN, sinkFraction = 0.825f) }
                            .size(ledgeBtnDp)
                    ) {
                        BounceImageButton(
                            drawableRes = R.drawable.btn_daily_login,
                            contentDescription = "Daily login",
                            enablePulse = state.dailyLoginStatus.canClaimToday,
                            onClick = {
                                if (!canOpenHudDialog) return@BounceImageButton
                                actions.onButtonClick()
                                actions.onRefreshDailyLogin()
                                state.showDailyLogin = true
                                actions.onDialogShow()
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        if (state.dailyLoginStatus.canClaimToday) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE53935))
                                    .border(2.dp, Color.White, CircleShape)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .absoluteOffset { ledgeOffset(LEDGE_MISSIONS, sinkFraction = 0.88f) }
                            .size(ledgeBtnDp)
                    ) {
                        val missionsClaimable = state.dailyMissionStatus.hasClaimableReward || state.weeklyStarChestStatus.isReady
                        BounceImageButton(
                            drawableRes = R.drawable.btn_missions,
                            contentDescription = "Daily missions",
                            enablePulse = missionsClaimable,
                            onClick = {
                                if (!canOpenHudDialog) return@BounceImageButton
                                actions.onButtonClick()
                                actions.onRefreshDailyMissions()
                                state.showDailyMissions = true
                                actions.onDialogShow()
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        if (missionsClaimable) {
                            val badgeCount = state.dailyMissionStatus.totalClaimableCount +
                                if (state.weeklyStarChestStatus.isReady) 1 else 0
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(if (badgeCount > 1) 18.dp else 14.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE53935))
                                    .border(2.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (badgeCount > 1) {
                                    Text(
                                        text = badgeCount.toString(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        lineHeight = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }

                MapStateBar(
                    coin = state.coin,
                    onBackClick = handleBack,
                    onShopClick = {
                        if (!canOpenHudDialog) return@MapStateBar
                        actions.onButtonClick()
                        state.showShop = true
                        actions.onDialogShow()
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(
                            WindowInsets.statusBars.union(
                                WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                            )
                        )
                )

                // Settings button bottom-left above ad banner
                BounceImageButton(
                    drawableRes = R.drawable.btn_setting,
                    contentDescription = "Settings",
                    onClick = {
                        if (!canOpenHudDialog) return@BounceImageButton
                        actions.onButtonClick()
                        musicEnabled = actions.getMusicEnabled()
                        soundEnabled = actions.getSoundEnabled()
                        hintEnabled = actions.getHintEnabled()
                        state.showSettings = true
                        actions.onDialogShow()
                    },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Start))
                        .padding(dimens.spacing.sm)
                        .size(dimens.button.round)
                )

                // Player profile button mirrors the settings button on the opposite side.
                // Shows a subtle indicator dot when cloud sign-in needs attention inside the dialog.
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.End))
                        .padding(dimens.spacing.sm)
                        .size(dimens.button.round)
                ) {
                    BounceImageButton(
                        drawableRes = R.drawable.btn_player,
                        contentDescription = "Player profile",
                        onClick = {
                            if (!canOpenHudDialog) return@BounceImageButton
                            actions.onButtonClick()
                            state.showPlayerName = true
                            actions.onDialogShow()
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    if (state.cloudSignInFailed) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(1.dp)
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE53935))
                                .border(2.dp, Color.White, CircleShape)
                        )
                    }
                }
            }

            // Bottom AdMob banner with navigation bar inset
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF263238))
                    .windowInsetsPadding(
                        WindowInsets.navigationBars.union(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                BannerAd(R.string.ad_map_banner)
            }
        }

        if (debugLevels && showLevelJump) {
            val levelNumber = jumpText.toIntOrNull()?.takeIf { it in 1..MAP_TOTAL_LEVELS }
            AlertDialog(
                onDismissRequest = { showLevelJump = false },
                title = { Text("Go to level") },
                text = {
                    OutlinedTextField(
                        value = jumpText,
                        onValueChange = { jumpText = it.filter(Char::isDigit).take(10) },
                        label = { Text("Level number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = levelNumber != null,
                        onClick = {
                            levelNumber?.let { savedPage = (it - 1) / levelsPerPage }
                            showLevelJump = false
                        }
                    ) { Text("Go") }
                },
                dismissButton = {
                    TextButton(onClick = { showLevelJump = false }) { Text("Cancel") }
                }
            )
        }

        // Dialog overlays
        LevelDialogOverlay(
            visible = state.levelDialog != null,
            level = state.levelDialog?.level ?: 1,
            stars = state.levelDialog?.stars ?: 0,
            targetTextRes = state.levelDialog?.targetTextRes ?: R.string.txt_level_type_pop,
            monkeyRes = state.levelDialog?.monkeyRes ?: R.drawable.monkey_target_pop,
            onPlay = {
                val lvl = state.levelDialog?.level ?: return@LevelDialogOverlay
                actions.onButtonClick()
                state.levelDialog = null
                actions.onStartGame(lvl)
            },
            onDismiss = {
                actions.onButtonClick()
                state.levelDialog = null
                actions.onDialogDismiss()
            }
        )

        // Hide parent modals while a child dialog (Confirm / AdCoin / Reward / Error) is visible
        // to eliminate double-scrim darkening, and render Reward/Error last so they are always topmost.
        val hasChildOverlay = state.newBoosterRes != null || state.showError
        val hasShopChildOverlay = state.confirmProduct != null || state.showAdCoin || hasChildOverlay

        ShopDialogOverlay(
            visible = state.showShop && !hasShopChildOverlay,
            products = state.products,
            onProductClick = { product ->
                actions.onButtonClick()
                if (product.price == 0) {
                    state.showAdCoin = true
                    actions.onDialogShow()
                } else {
                    state.pendingPurchaseTransactionId = null
                    state.confirmProduct = product
                    actions.onDialogShow()
                }
            },
            onDismiss = {
                actions.onButtonClick()
                state.showShop = false
                actions.onDialogDismiss()
            }
        )

        ConfirmDialogOverlay(
            visible = state.confirmProduct != null && !hasChildOverlay,
            product = state.confirmProduct,
            coinBalance = state.coin,
            onConfirm = { quantity ->
                val product = state.confirmProduct ?: return@ConfirmDialogOverlay
                if (state.purchaseInFlight) return@ConfirmDialogOverlay
                actions.onButtonClick()
                val transactionId = state.pendingPurchaseTransactionId
                    ?: java.util.UUID.randomUUID().toString().also { state.pendingPurchaseTransactionId = it }
                completeShopPurchase(product, quantity, transactionId)
            },
            onDismiss = {
                if (state.purchaseInFlight) return@ConfirmDialogOverlay
                actions.onButtonClick()
                state.confirmProduct = null
                state.pendingPurchaseTransactionId = null
                actions.onDialogDismiss()
            }
        )

        WheelDialogOverlay(
            visible = state.showWheel && !hasChildOverlay,
            wheelStatus = state.wheelStatus,
            spinPending = state.wheelSpinPending,
            spinTriggerToken = state.wheelSpinToken,
            targetDegree = state.wheelTargetDegree,
            onSpinSound = { actions.onWheelSpinSound() },
            onPlayFree = {
                actions.onButtonClick()
                startFreeWheelSpin(
                    com.ravlal.monkeypop.shop.PrizeManager.pickWeightedTargetDegree(),
                    java.util.UUID.randomUUID().toString()
                )
            },
            onWatchAd = {
                actions.onButtonClick()
                actions.onRequestWheelAd()
            },
            onCountdownFinished = {
                actions.onRefreshWheelStatus()
            },
            onSpinComplete = { _ ->
                if (state.wheelAwardGate.claim(state.wheelSpinToken)) {
                    val openLvl = state.wheelOpenLevelAfterPrize
                    state.showWheel = false
                    // The wheel payout is committed before the animation starts.
                    val prizeRes = state.preparedWheelPrizeRes.takeIf { it != 0 }
                    if (prizeRes != null) {
                        val seg = com.ravlal.monkeypop.shop.PrizeManager.segmentForDegree(state.wheelTargetDegree)
                        state.showReward(
                            drawableRes = prizeRes,
                            title = "Wheel Prize!",
                            amountLabel = seg.rewardLabel,
                            openLevelAfter = openLvl
                        )
                    } else {
                        state.showLevelAfterNewBooster = openLvl
                    }
                    actions.onPlayWinSound()
                }
            },
            onDismiss = {
                actions.onButtonClick()
                state.showWheel = false
                actions.onDialogDismiss()
            }
        )

        DailyLoginDialogOverlay(
            visible = state.showDailyLogin && !hasChildOverlay,
            status = state.dailyLoginStatus,
            claimInFlight = state.dailyLoginInFlight,
            onClaimToday = {
                actions.onButtonClick()
                actions.onClaimDailyLoginToday()
            },
            onClaimToday2xAd = {
                actions.onButtonClick()
                actions.onRequestDailyLogin2xAd()
            },
            onRecoverMissedAd = { dayIndex ->
                actions.onButtonClick()
                actions.onRequestDailyLoginRecoverAd(dayIndex)
            },
            onCountdownFinished = {
                actions.onRefreshDailyLogin()
            },
            onDismiss = {
                actions.onButtonClick()
                state.showDailyLogin = false
                actions.onDialogDismiss()
            }
        )

        DailyMissionsDialogOverlay(
            visible = state.showDailyMissions && !hasChildOverlay,
            status = state.dailyMissionStatus,
            weeklyStatus = state.weeklyStarChestStatus,
            claimInFlight = state.dailyMissionsInFlight,
            onClaimMission = { missionId ->
                actions.onButtonClick()
                actions.onClaimDailyMission(missionId)
            },
            onClaimChest = {
                actions.onButtonClick()
                actions.onClaimDailyMissionChest()
            },
            onClaimChestBoosterAd = {
                actions.onButtonClick()
                actions.onClaimDailyMissionChestBoosterAd()
            },
            onClaimWeeklyChest = {
                actions.onButtonClick()
                actions.onClaimWeeklyStarChest()
            },
            onClaimWeeklyChestBoosterAd = {
                actions.onButtonClick()
                actions.onClaimWeeklyStarChestBoosterAd()
            },
            chestBoosterAdAvailable = com.ravlal.monkeypop.BuildConfig.ADS_ENABLED,
            onCountdownFinished = {
                actions.onRefreshDailyMissions()
            },
            onDismiss = {
                actions.onButtonClick()
                state.showDailyMissions = false
                actions.onDialogDismiss()
            }
        )

        AdCoinDialogOverlay(
            visible = state.showAdCoin && !hasChildOverlay,
            onWatchAd = {
                actions.onButtonClick()
                state.showAdCoin = false
                actions.onRequestCoinAd()
            },
            onDismiss = {
                actions.onButtonClick()
                state.showAdCoin = false
                actions.onDialogDismiss()
            }
        )

        SettingDialogOverlay(
            visible = state.showSettings && !hasChildOverlay,
            musicEnabled = musicEnabled,
            soundEnabled = soundEnabled,
            hintEnabled = hintEnabled,
            hapticsEnabled = hapticsEnabled,
            reducedMotionEnabled = reducedMotionEnabled,
            colorAssistEnabled = colorAssistEnabled,
            onToggleMusic = { musicEnabled = actions.onToggleMusic() },
            onToggleSound = { soundEnabled = actions.onToggleSound() },
            onToggleHaptics = {
                hapticsEnabled = actions.onToggleHaptics()
            },
            onToggleReducedMotion = { reducedMotionEnabled = actions.onToggleReducedMotion() },
            onToggleColorAssist = { colorAssistEnabled = actions.onToggleColorAssist() },
            onToggleHint = {
                actions.onButtonClick()
                hintEnabled = actions.onToggleHint()
            },
            notificationsEnabled = notificationsEnabled,
            onToggleNotifications = {
                actions.onButtonClick()
                if (notificationsEnabled) {
                    notificationsEnabled = actions.onSetNotificationsEnabled(false)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !SmartNotificationScheduler.hasOsPermission(mapContext)
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    notificationsEnabled = actions.onSetNotificationsEnabled(true)
                }
            },
            onDismiss = {
                actions.onButtonClick()
                state.showSettings = false
                actions.onDialogDismiss()
            }
        )

        PlayerNameDialogOverlay(
            visible = state.showPlayerName && !hasChildOverlay,
            playerName = PlayGamesStats.resolveDisplayPlayerName(
                savedName = state.playerName,
                hasCustomName = state.profileNameSet,
                gamerDisplayName = state.gamerDisplayName
            ),
            avatarBitmap = state.gamerAvatarBitmap,
            completedLevels = state.completedLevels,
            totalStars = state.totalStars,
            threeStarLevels = state.threeStarLevels,
            currentLevel = state.currentLevel,
            totalLevels = MAP_TOTAL_LEVELS,
            allowTestReset = actions.canResetTestProgress(),
            resetting = state.resettingTestProgress,
            onReset = {
                if (!state.resettingTestProgress) {
                    state.resettingTestProgress = true
                    actions.onResetTestProgress()
                }
            },
            showCloudSignIn = state.cloudSignInFailed,
            onCloudSignIn = {
                actions.onButtonClick()
                actions.onRetryCloudSignIn()
            },
            onOpenMedals = {
                actions.onButtonClick()
                val activity = mapContext.findActivity()
                if (activity != null) {
                    PlayGamesStats.openAchievements(activity)
                } else {
                    Toast.makeText(mapContext, "Medals unavailable", Toast.LENGTH_SHORT).show()
                }
            },
            onOpenHighScores = {
                actions.onButtonClick()
                val activity = mapContext.findActivity()
                if (activity != null) {
                    PlayGamesStats.openLeaderboard(activity)
                } else {
                    Toast.makeText(mapContext, "High Scores unavailable", Toast.LENGTH_SHORT).show()
                }
            },
            onSaveName = { newName ->
                val saved = actions.onSavePlayerName(newName)
                if (saved) {
                    state.playerName = newName
                    state.profileNameSet = true
                }
                saved
            },
            onDismiss = {
                actions.onButtonClick()
                state.showPlayerName = false
                actions.onDialogDismiss()
            }
        )

        // Always rendered last so reward celebrations and connection errors sit on top of everything
        // and match handleBack() priority cleanly.
        NewBoosterDialogOverlay(
            visible = state.newBoosterRes != null && !state.showError,
            drawableRes = state.newBoosterRes ?: R.drawable.product_fireball,
            title = state.newBoosterTitle,
            amountLabel = state.newBoosterAmountLabel,
            onNext = {
                actions.onButtonClick()
                val showLvl = state.showLevelAfterNewBooster
                state.clearReward()
                actions.onDialogDismiss()
                val isLastLevelCleared = state.currentLevel >= MAP_TOTAL_LEVELS &&
                    state.levelStars.containsKey(MAP_TOTAL_LEVELS)
                if (showLvl && !isLastLevelCleared) {
                    openLevelDialog(state.currentLevel)
                }
            }
        )

        ErrorDialogOverlay(
            visible = state.showError,
            onRetry = {
                actions.onButtonClick()
                val retry = state.pendingRetryAction
                state.showError = false
                state.pendingRetryAction = null
                state.pendingPurchaseTransactionId = null
                retry?.invoke()
            },
            onDismiss = {
                actions.onButtonClick()
                state.showError = false
                state.pendingRetryAction = null
                state.pendingPurchaseTransactionId = null
                actions.onDialogDismiss()
            }
        )
    }
}

@Composable
private fun JungleTrophyHudButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotionEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "trophyPressScale"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { contentDescription = "High Scores" }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = minOf(size.width, size.height)
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val outerR = minDim * 0.465f
            val innerR = outerR * 0.80f

            // Soft drop shadow
            drawCircle(
                color = Color.Black.copy(alpha = 0.34f),
                radius = outerR * 0.98f,
                center = Offset(cx, cy + minDim * 0.038f)
            )
            // Outer carved wooden rim + 3D bottom lip
            drawCircle(
                color = Color(0xFF6B3209),
                radius = outerR,
                center = Offset(cx, cy + minDim * 0.022f)
            )
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFE08C34), Color(0xFFA85A18), Color(0xFF6B3209)),
                    startY = cy - outerR,
                    endY = cy + outerR
                ),
                radius = outerR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(0xFF2D1203),
                radius = outerR,
                center = Offset(cx, cy),
                style = Stroke(width = minDim * 0.030f)
            )
            // Inner glossy golden face
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFEA8A), Color(0xFFFFB92E), Color(0xFFD9790B)),
                    startY = cy - innerR,
                    endY = cy + innerR
                ),
                radius = innerR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(0xFF7B3B05),
                radius = innerR,
                center = Offset(cx, cy),
                style = Stroke(width = minDim * 0.022f)
            )
            // Upper gloss highlight arc
            drawArc(
                color = Color.White.copy(alpha = 0.55f),
                startAngle = 212f,
                sweepAngle = 116f,
                useCenter = false,
                topLeft = Offset(cx - innerR * 0.78f, cy - innerR * 0.78f),
                size = androidx.compose.ui.geometry.Size(innerR * 1.56f, innerR * 1.56f),
                style = Stroke(width = minDim * 0.055f, cap = StrokeCap.Round)
            )
        }
        // Subtle dark brown shadow offset behind white trophy icon for crisp contrast on gold
        TrophyTabIcon(
            color = Color(0xFF6B3209).copy(alpha = 0.65f),
            modifier = Modifier
                .fillMaxSize(0.54f)
                .offset(y = 1.5.dp)
        )
        TrophyTabIcon(
            color = Color.White,
            modifier = Modifier.fillMaxSize(0.54f)
        )
    }
}

@Composable
private fun MapStateBar(
    coin: Int,
    onBackClick: () -> Unit,
    onShopClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dimens = MonkeyPopTheme.dimens
    val barHeight = dimens.image.stateBarHeight
    val backSize = dimens.button.round.coerceAtMost(barHeight)
    val pillHeight = (dimens.image.stateBoardHeight * 0.62f).coerceIn(28.dp, 32.dp)
    val pillWidth = pillHeight * 3.476f
    val bananaSize = pillHeight * 1.24f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(backSize + 4.dp)
                .padding(horizontal = dimens.spacing.sm, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            JungleBackButton(
                onClick = onBackClick,
                size = backSize,
                contentDescription = "Back to home"
            )

            // Compact balance pill vertically centered with the back button, full 48dp touch height.
            Box(
                modifier = Modifier
                    .height(backSize.coerceAtLeast(48.dp))
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onShopClick
                    ),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .width(pillWidth + bananaSize * 0.22f)
                        .height(bananaSize.coerceAtLeast(pillHeight)),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Box(
                        modifier = Modifier
                            .width(pillWidth)
                            .height(pillHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        SampledImage(
                            drawableRes = R.drawable.board_state_field,
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            maxWidthPx = 420,
                            maxHeightPx = 120,
                            modifier = Modifier.fillMaxSize()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = pillHeight * 0.80f, end = pillHeight * 0.84f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = compactCount(coin),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 15.sp,
                                    lineHeight = 16.sp
                                ),
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                    Image(
                        painter = painterResource(id = R.drawable.banana_coin),
                        contentDescription = "Banana balance",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(bananaSize)
                    )
                }
            }
        }
    }
}

@Composable
private fun MapPageSelector(
    firstLevel: Int,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onJump: (() -> Unit)?,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val lastLevel = LevelMapPaging.range((firstLevel - 1) / levelsPerPage).last
    val label = "$firstLevel–$lastLevel"
    val style = JungleButtonStyle.GREEN
    Box(
        modifier = modifier.widthIn(max = 152.dp).fillMaxWidth().height(48.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.fillMaxWidth().height(40.dp)) { JunglePillFace(style) }
        OutlinedBalooText(
            text = label,
            fontSize = LevelMapPaging.labelFontSizeSp(label.length).sp,
            fillColor = style.textColor,
            outlineColor = style.textOutline,
            outlineWidthDp = 1.5.dp,
            modifier = Modifier.padding(bottom = 3.dp).then(if (onJump != null) Modifier.clickable(onClick = onJump) else Modifier)
        )
        if (canGoBack) {
            MapPageArrow(false, Modifier.align(androidx.compose.ui.AbsoluteAlignment.CenterLeft)) { onStep(-1) }
        }
        if (canGoForward) {
            MapPageArrow(true, Modifier.align(androidx.compose.ui.AbsoluteAlignment.CenterRight)) { onStep(1) }
        }
    }
}

@Composable
private fun MapPageArrow(forward: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier.size(48.dp).clip(CircleShape)
            .clickable(role = Role.Button,
                onClickLabel = if (forward) "Next levels" else "Previous levels",
                onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.offset(y = (-1).dp).size(24.dp)) {
            val dx = if (forward) 3.dp.toPx() else -3.dp.toPx()
            val dy = 6.dp.toPx()
            val tip = center + Offset(dx, 0f)
            drawLine(White, center + Offset(-dx, -dy), tip, 4.dp.toPx(), StrokeCap.Round)
            drawLine(White, center + Offset(-dx, dy), tip, 4.dp.toPx(), StrokeCap.Round)
        }
    }
}

@Composable
private fun CurrentLevelMonkey(level: Int, onClick: () -> Unit, modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "Current level")
    val hop by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(keyframes {
            durationMillis = 2400
            0f at 0 using FastOutSlowInEasing
            -0.15f at 120 using LinearOutSlowInEasing
            1f at 360 using FastOutSlowInEasing
            -0.12f at 610 using LinearOutSlowInEasing
            0f at 760
        }),
        label = "Monkey hop"
    )
    SampledImage(
        drawableRes = R.drawable.monkey_sit,
        contentDescription = "Play current level $level",
        contentScale = ContentScale.Fit,
        maxWidthPx = 320,
        maxHeightPx = 320,
        modifier = modifier.clickable(role = Role.Button, onClick = onClick)
            .graphicsLayer {
                translationY = -size.height * 0.14f * hop
                scaleX = 1f + 0.035f * hop
                scaleY = 1f + 0.045f * hop
            }
    )
}

@Composable
private fun MapLevelButton(
    level: Int,
    unlocked: Boolean,
    stars: Int,
    btnSize: androidx.compose.ui.unit.Dp,
    touchBoxSize: androidx.compose.ui.unit.Dp,
    starWidth: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(touchBoxSize)
            .clickable(
                enabled = level > 0 && unlocked,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(btnSize),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(
                    id = if (unlocked) R.drawable.btn_level else R.drawable.btn_level_lock
                ),
                contentDescription = if (level > 0) buildString {
                    append("Level $level, ")
                    append(if (unlocked) "unlocked" else "locked")
                    if (stars > 0) append(", $stars stars")
                } else null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            if (level > 0) {
                val density = androidx.compose.ui.platform.LocalDensity.current
                val number = level.toString()
                val splitAt = (number.length + 1) / 2
                val twoLines = number.length >= 6
                val label = if (twoLines) number.substring(0, splitAt) + "\n" + number.substring(splitAt) else number
                val digitScale = when (if (twoLines) splitAt else number.length) {
                    1, 2 -> 0.44f
                    3 -> 0.32f
                    4 -> 0.25f
                    else -> 0.20f
                }
                val faceFontSize = with(density) { (btnSize * digitScale).toSp() }
                val fontSize = minOf(MaterialTheme.typography.titleLarge.fontSize.value, faceFontSize.value).sp
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge,
                    fontSize = fontSize,
                    lineHeight = fontSize * 0.95f,
                    color = if (unlocked) Brown else White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = if (twoLines) 2 else 1,
                    softWrap = false,
                    modifier = Modifier.offset(y = btnSize * LEVEL_FACE_CENTER_Y_OFFSET)
                )
            }

            if (level > 0 && stars > 0) {
                val starRes = when (stars) {
                    1 -> R.drawable.star_set_01
                    2 -> R.drawable.star_set_02
                    else -> R.drawable.star_set_03
                }
                Image(
                    painter = painterResource(id = starRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = btnSize * 0.20f - starWidth * 0.45f)
                        .width(starWidth)
                        .aspectRatio(2f / 1f)
                )
            }
        }
    }
}

@Preview(name = "Level tile numbers", widthDp = 320, heightDp = 210)
@Composable
private fun LevelTileNumbersPreview() {
    MonkeyPopTheme {
        Column(
            modifier = Modifier.background(Color(0xFF70A83D)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(listOf(1, 2, 3, 99), listOf(999, 1999, 9999, 99999), listOf(999999, 1000000)).forEach { levels ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    levels.forEach { level ->
                        MapLevelButton(
                            level = level,
                            unlocked = true,
                            stars = 0,
                            btnSize = 60.dp,
                            touchBoxSize = 64.dp,
                            starWidth = 48.dp,
                            onClick = {}
                        )
                    }
                }
            }
        }
    }
}

private fun createPreviewMapState() = MapScreenState(
    initialLevelStars = mapOf(1 to 3, 2 to 2, 3 to 3, 4 to 1, 5 to 2),
    initialCurrentLevel = 6,
    initialCoin = 1250,
    initialLives = 4,
    initialLivesTime = "14:32",
    initialLivesFull = false,
    initialWheelReady = true,
    initialPlayerName = "Player",
    products = emptyList()
)

private val PreviewMapActions = object : MapScreenActions {
    override fun getMusicEnabled() = true
    override fun getSoundEnabled() = true
    override fun getHintEnabled() = true
    override fun onToggleMusic() = true
    override fun onToggleSound() = true
    override fun getHapticsEnabled() = true
    override fun getReducedMotionEnabled() = false
    override fun getColorAssistEnabled() = false
    override fun onToggleHaptics() = true
    override fun onToggleReducedMotion() = false
    override fun onToggleColorAssist() = false
    override fun onToggleHint() = true
    override fun onButtonClick() {}
    override fun onDialogShow() {}
    override fun onDialogDismiss() {}
    override fun onWheelSpinSound() {}
    override fun onPlayWinSound() {}
    override suspend fun getLevelDialogData(level: Int): LevelDialogData? = null
    override fun isWheelReady() = true
    override suspend fun onWheelSpinReward(degreeMod360: Int, transactionId: String, freeSpin: Boolean) =
        WheelSpinClaimResult.INELIGIBLE to 0
    override fun onRequestWheelAd() {}
    override fun onRequestCoinAd() {}
    override fun onRequestLivesAd() {}
    override suspend fun onPurchaseProduct(product: ShopProductUi, quantity: Int, transactionId: String) = true
    override fun hasEnoughLives() = true
    override fun onStartGame(level: Int) {}
    override fun onNavigateBackToMenu() {}
}

@Preview(name = "Map Phone", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun MapPhonePreview() {
    MonkeyPopTheme {
        MapScreen(
            state = remember { createPreviewMapState() },
            actions = PreviewMapActions
        )
    }
}

@Preview(name = "Map Small Phone", device = "spec:width=320dp,height=568dp,dpi=320")
@Composable
private fun MapSmallPhonePreview() {
    MonkeyPopTheme {
        MapScreen(
            state = remember { createPreviewMapState() },
            actions = PreviewMapActions
        )
    }
}

@Preview(name = "Map Tablet", device = "spec:width=800dp,height=1280dp,dpi=240")
@Composable
private fun MapTabletPreview() {
    MonkeyPopTheme {
        MapScreen(
            state = remember { createPreviewMapState() },
            actions = PreviewMapActions
        )
    }
}

@Preview(name = "Map Landscape", device = "spec:width=800dp,height=360dp,dpi=320")
@Composable
private fun MapLandscapePreview() {
    MonkeyPopTheme {
        MapScreen(
            state = remember { createPreviewMapState() },
            actions = PreviewMapActions
        )
    }
}
