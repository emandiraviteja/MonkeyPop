package com.ravlal.monkeypop.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.ui.components.BounceGifButton
import com.ravlal.monkeypop.ui.components.BounceImageButton
import com.ravlal.monkeypop.ui.components.FloatingAmbientParticles
import com.ravlal.monkeypop.ui.components.SampledImage
import com.ravlal.monkeypop.ui.components.rememberIsNight
import com.ravlal.monkeypop.ui.components.popInEntrance
import com.ravlal.monkeypop.ui.dialogs.ExitDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.PrivacyConsentDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.ProfileNameDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.SettingDialogOverlay
import com.ravlal.monkeypop.ui.theme.BalooFontFamily
import com.ravlal.monkeypop.ui.theme.MonkeyPopTheme
import com.ravlal.monkeypop.ui.theme.White
import kotlinx.coroutines.delay

/**
 * Callbacks bridging [MenuScreen] to host Fragment/Activity audio, preferences, and navigation.
 */
interface MenuScreenActions {
    fun hasProfileName(): Boolean
    fun onSaveProfileName(name: String): Boolean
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
    fun onPlayButtonClick()
    fun onDialogShow()
    fun onDialogDismiss()
    fun onNavigateToMap()
    fun onExitApp()
}

@Composable
fun MenuScreen(
    versionName: String,
    actions: MenuScreenActions,
    onBackTriggerReady: ((() -> Unit) -> Unit)? = null
) {
    var showSettings by remember { mutableStateOf(false) }
    var showPrivacyConsent by remember { mutableStateOf(false) }
    var showExit by remember { mutableStateOf(false) }
    var profileNameSet by remember { mutableStateOf(actions.hasProfileName()) }

    var musicEnabled by remember { mutableStateOf(actions.getMusicEnabled()) }
    var soundEnabled by remember { mutableStateOf(actions.getSoundEnabled()) }
    var hapticsEnabled by remember { mutableStateOf(actions.getHapticsEnabled()) }
    var reducedMotionEnabled by remember { mutableStateOf(actions.getReducedMotionEnabled()) }
    var colorAssistEnabled by remember { mutableStateOf(actions.getColorAssistEnabled()) }
    var hintEnabled by remember { mutableStateOf(actions.getHintEnabled()) }

    val openExitDialog: () -> Unit = {
        if (!profileNameSet) {
            Unit
        } else if (showPrivacyConsent) {
            showPrivacyConsent = false
            actions.onDialogDismiss()
        } else if (showSettings) {
            showSettings = false
            actions.onDialogDismiss()
        } else if (!showExit) {
            showExit = true
            actions.onDialogShow()
        }
    }

    LaunchedEffect(onBackTriggerReady) {
        onBackTriggerReady?.invoke(openExitDialog)
    }

    LaunchedEffect(profileNameSet) {
        if (!profileNameSet) actions.onDialogShow()
    }

    BackHandler(enabled = profileNameSet && !showSettings && !showPrivacyConsent && !showExit) {
        openExitDialog()
    }

    MenuScreenContent(
        versionName = versionName,
        onStartClick = {
            if (profileNameSet && !showSettings && !showPrivacyConsent && !showExit) {
                actions.onPlayButtonClick()
                actions.onNavigateToMap()
            }
        },
        onSettingsClick = {
            if (!showExit && !showPrivacyConsent) {
                actions.onPlayButtonClick()
                musicEnabled = actions.getMusicEnabled()
                soundEnabled = actions.getSoundEnabled()
                hapticsEnabled = actions.getHapticsEnabled()
                reducedMotionEnabled = actions.getReducedMotionEnabled()
                colorAssistEnabled = actions.getColorAssistEnabled()
                hintEnabled = actions.getHintEnabled()
                showSettings = true
                actions.onDialogShow()
            }
        },
        onPrivacyClick = {
            if (!showExit && !showSettings) {
                actions.onPlayButtonClick()
                showPrivacyConsent = true
                actions.onDialogShow()
            }
        }
    )

    SettingDialogOverlay(
        visible = showSettings,
        musicEnabled = musicEnabled,
        soundEnabled = soundEnabled,
        hapticsEnabled = hapticsEnabled,
        reducedMotionEnabled = reducedMotionEnabled,
        colorAssistEnabled = colorAssistEnabled,
        hintEnabled = hintEnabled,
        onToggleMusic = {
            musicEnabled = actions.onToggleMusic()
        },
        onToggleSound = {
            soundEnabled = actions.onToggleSound()
        },
        onToggleHaptics = {
            hapticsEnabled = actions.onToggleHaptics()
        },
        onToggleReducedMotion = { reducedMotionEnabled = actions.onToggleReducedMotion() },
        onToggleColorAssist = { colorAssistEnabled = actions.onToggleColorAssist() },
        onToggleHint = {
            actions.onPlayButtonClick()
            hintEnabled = actions.onToggleHint()
        },
        onDismiss = {
            actions.onPlayButtonClick()
            showSettings = false
            actions.onDialogDismiss()
        }
    )

    PrivacyConsentDialogOverlay(
        visible = showPrivacyConsent,
        onDismiss = {
            actions.onPlayButtonClick()
            showPrivacyConsent = false
            actions.onDialogDismiss()
        }
    )

    ExitDialogOverlay(
        visible = showExit,
        onConfirmExit = {
            actions.onPlayButtonClick()
            showExit = false
            actions.onDialogDismiss()
            actions.onExitApp()
        },
        onDismiss = {
            actions.onPlayButtonClick()
            showExit = false
            actions.onDialogDismiss()
        }
    )

    ProfileNameDialogOverlay(
        visible = !profileNameSet,
        onSaveName = { name ->
            if (actions.onSaveProfileName(name)) {
                profileNameSet = true
                actions.onDialogDismiss()
            }
        }
    )
}

@Composable
internal fun MenuScreenContent(
    versionName: String,
    onStartClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onPrivacyClick: () -> Unit = {}
) {
    val dimens = MonkeyPopTheme.dimens
    val infinite = rememberInfiniteTransition(label = "menuAmbient")

    // Rotating light rays behind logo
    val raysRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "raysRotation"
    )
    val raysAlpha by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "raysAlpha"
    )

    // Logo entrance overshoot + gentle breathing pulse
    val isPreview = androidx.compose.ui.platform.LocalInspectionMode.current
    val logoEntrance = remember { Animatable(if (isPreview) 1f else 0f) }
    LaunchedEffect(isPreview) {
        if (isPreview) return@LaunchedEffect
        delay(220L)
        logoEntrance.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }
    val logoPulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoPulse"
    )

    // Playful monkey float + sway
    val monkeyFloatY by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "monkeyFloatY"
    )
    val monkeyRotation by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "monkeyRotation"
    )
    val monkeyScale by infinite.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "monkeyScale"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed edge-to-edge background (downsampled from 4012x5483 to screen size)
        SampledImage(
            drawableRes = if (rememberIsNight()) R.drawable.menu_home_night else R.drawable.menu_home_day,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            useRgb565 = true,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle ambient floating bubbles/sparkles
        FloatingAmbientParticles(count = 16)

        // Bottom jungle foreground anchored at native aspect ratio (839x291)
        Image(
            painter = painterResource(id = R.drawable.foreground_menu),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            alignment = Alignment.BottomCenter,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .aspectRatio(839f / 291f)
        )

        // Safe-area foreground content adapting cleanly to portrait vs landscape
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val playHeight = if (dimens.isLandscape) {
                (dimens.screenHeight * 0.24f).coerceIn(64.dp, dimens.button.startHeight)
            } else {
                (dimens.screenHeight * 0.12f).coerceIn(60.dp, (dimens.button.startHeight * 0.96f).coerceAtLeast(60.dp))
            }

            if (dimens.isLandscape) {
                val landLogoWidth = (dimens.screenWidth * 0.42f)
                    .coerceAtMost(dimens.screenHeight * 0.90f)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = dimens.button.wheel + dimens.spacing.md,
                            end = dimens.spacing.lg,
                            top = dimens.spacing.xs,
                            bottom = dimens.spacing.sm
                        ),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Top
                    ) {
                        Spacer(modifier = Modifier.height(dimens.spacing.xs))
                        MenuLogoHero(
                            logoWidth = landLogoWidth,
                            raysSize = landLogoWidth * 0.95f,
                            raysRotation = raysRotation,
                            raysAlpha = raysAlpha,
                            logoScale = logoEntrance.value * logoPulse
                        )
                    }
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        val fitSize = minOf(maxWidth, maxHeight) * 0.92f
                        MenuMonkeyHero(
                            size = fitSize.coerceAtMost(dimens.image.logoCharacter * 1.15f),
                            floatY = monkeyFloatY,
                            rotation = monkeyRotation,
                            scale = monkeyScale
                        )
                    }
                }
            } else {
                // Portrait phone, small phone & tablet layout
                val portraitLogoWidth = (dimens.screenWidth * 0.88f)
                    .coerceAtMost(dimens.image.logoWidth)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = if (dimens.isCompactHeight) dimens.spacing.xs else dimens.spacing.sm
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MenuLogoHero(
                        logoWidth = portraitLogoWidth,
                        raysSize = portraitLogoWidth * 0.98f,
                        raysRotation = raysRotation,
                        raysAlpha = raysAlpha,
                        logoScale = logoEntrance.value * logoPulse
                    )

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(
                                start = dimens.spacing.sm,
                                end = dimens.spacing.xs,
                                bottom = dimens.spacing.lg
                            ),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        val fitSize = minOf(maxWidth * 0.82f, maxHeight * 0.98f)
                            .coerceAtMost(dimens.image.logoCharacter * 1.08f)
                        MenuMonkeyHero(
                            size = fitSize,
                            floatY = monkeyFloatY,
                            rotation = monkeyRotation,
                            scale = monkeyScale
                        )
                    }
                }
            }

            // Play button pinned to exact screen center across all devices & orientations
            BounceGifButton(
                gifRes = R.drawable.home_play,
                contentDescription = "Start game",
                onClick = onStartClick,
                modifier = Modifier
                    .align(Alignment.Center)
                    .height(playHeight)
                    .aspectRatio(512f / 341f)
                    .popInEntrance(delayIndex = 2, initialDelayMs = 150L)
            )

            // Settings button bottom-left
            BounceImageButton(
                drawableRes = R.drawable.btn_setting,
                contentDescription = "Settings",
                onClick = onSettingsClick,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(dimens.spacing.sm)
                    .size(dimens.button.round)
                    .popInEntrance(delayIndex = 3, initialDelayMs = 200L)
            )

            // Privacy & Consent button bottom-right
            BounceImageButton(
                drawableRes = R.drawable.btn_policy,
                contentDescription = "Privacy & Consent",
                onClick = onPrivacyClick,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(dimens.spacing.sm)
                    .size(dimens.button.round)
                    .popInEntrance(delayIndex = 3, initialDelayMs = 200L)
            )

            // Version and developer credit bottom-center
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = dimens.spacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val footerTextStyle = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = BalooFontFamily,
                    lineHeight = 12.sp,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.55f),
                        offset = Offset(0f, 3f),
                        blurRadius = 6f
                    )
                )
                Text(
                    text = "v$versionName",
                    style = footerTextStyle,
                    color = White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Developed by Emandi Raviteja",
                    style = footerTextStyle.copy(
                        fontSize = 9.sp,
                        lineHeight = 10.sp
                    ),
                    color = White.copy(alpha = 0.9f),
                    fontWeight = FontWeight.Light
                )
            }
        }
    }
}

@Composable
private fun MenuLogoHero(
    logoWidth: androidx.compose.ui.unit.Dp,
    raysSize: androidx.compose.ui.unit.Dp,
    raysRotation: Float,
    raysAlpha: Float,
    logoScale: Float
) {
    // Keep layout height tight to the logo so spinning rays glow behind without pushing Play down.
    Box(
        modifier = Modifier
            .width(logoWidth)
            .height(logoWidth * 0.56f),
        contentAlignment = Alignment.Center
    ) {
        SampledImage(
            drawableRes = R.drawable.light_bg,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            maxWidthPx = 600,
            maxHeightPx = 600,
            modifier = Modifier
                .requiredSize(raysSize)
                .popInEntrance(delayIndex = 0)
                .graphicsLayer {
                    rotationZ = raysRotation
                    alpha = raysAlpha
                }
        )
        SampledImage(
            drawableRes = R.drawable.logo,
            contentDescription = "Monkey Pop",
            contentScale = ContentScale.Fit,
            maxWidthPx = 900,
            maxHeightPx = 450,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 1f)
                .graphicsLayer {
                    scaleX = logoScale
                    scaleY = logoScale
                }
        )
    }
}

@Composable
private fun MenuMonkeyHero(
    size: androidx.compose.ui.unit.Dp,
    floatY: Float,
    rotation: Float,
    scale: Float
) {
    SampledImage(
        drawableRes = R.drawable.home_monkey_catch,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        maxWidthPx = 640,
        maxHeightPx = 640,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                translationY = floatY.dp.toPx()
                rotationZ = rotation
                scaleX = scale
                scaleY = scale
            }
    )
}

@Preview(name = "Menu Phone", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun MenuPhonePreview() {
    MonkeyPopTheme {
        MenuScreenContent(
            versionName = "1.0",
            onStartClick = {},
            onSettingsClick = {}
        )
    }
}

@Preview(name = "Menu Small Phone", device = "spec:width=320dp,height=568dp,dpi=320")
@Composable
private fun MenuSmallPhonePreview() {
    MonkeyPopTheme {
        MenuScreenContent(
            versionName = "1.0",
            onStartClick = {},
            onSettingsClick = {}
        )
    }
}

@Preview(name = "Menu Tablet", device = "spec:width=800dp,height=1280dp,dpi=240")
@Composable
private fun MenuTabletPreview() {
    MonkeyPopTheme {
        MenuScreenContent(
            versionName = "1.0",
            onStartClick = {},
            onSettingsClick = {}
        )
    }
}

@Preview(name = "Menu Landscape", device = "spec:width=800dp,height=360dp,dpi=320")
@Composable
private fun MenuLandscapePreview() {
    MonkeyPopTheme {
        MenuScreenContent(
            versionName = "1.0",
            onStartClick = {},
            onSettingsClick = {}
        )
    }
}
