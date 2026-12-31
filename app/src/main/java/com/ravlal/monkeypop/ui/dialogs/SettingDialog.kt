package com.ravlal.monkeypop.ui.dialogs

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import com.ravlal.monkeypop.BuildConfig
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.services.ads.AdManager
import com.ravlal.monkeypop.services.ads.ConsentManager
import com.ravlal.monkeypop.services.ads.findActivity
import com.ravlal.monkeypop.services.cloud.PlayGamesStats
import com.ravlal.monkeypop.services.update.ReleaseNotesCatalog
import com.ravlal.monkeypop.ui.components.BounceImageButton
import com.ravlal.monkeypop.ui.components.GameDialogOverlay
import com.ravlal.monkeypop.ui.components.popInEntrance
import com.ravlal.monkeypop.ui.theme.BalooFontFamily
import com.ravlal.monkeypop.ui.theme.MonkeyPopTheme

private val ConsentCardFill = Color(0xFFFFF8E6)
private val ConsentCardBorder = Color(0xFFDFBE86)
private val ConsentTitleColor = Color(0xFF5A2C0A)
private val ConsentBodyColor = Color(0xFF6B4121)
private val ConsentMutedColor = Color(0xFF8C623D)
private val ConsentBadgeBg = Color(0xFFF3E2BE)
private val ConsentRowFill = Color(0xFFFFF2CF)
private val ConsentRowBorder = Color(0xFFD5A55A)
private val ShieldGreen = Color(0xFF2E9E12)
private val AdsBlue = Color(0xFF1A84E8)
private val CloudTeal = Color(0xFF1A968B)

/**
 * Compose replacement for legacy SettingDialog (dialog_setting.xml).
 * Smoothly animates the dialog card, uses jungle music/sound artwork, and lets players
 * review Privacy & Consent details and reopen Google's official Ad Privacy form when required.
 */
internal enum class SettingTab(val label: String) {
    SETTINGS("Settings"),
    HELP("Help"),
    LEADERBOARDS("Leaderboards")
}

@Composable
fun SettingDialogOverlay(
    visible: Boolean,
    musicEnabled: Boolean,
    soundEnabled: Boolean,
    hintEnabled: Boolean,
    hapticsEnabled: Boolean,
    reducedMotionEnabled: Boolean,
    colorAssistEnabled: Boolean,
    onToggleMusic: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHint: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleReducedMotion: () -> Unit,
    onToggleColorAssist: () -> Unit,
    onDismiss: () -> Unit,
    notificationsEnabled: Boolean = false,
    onToggleNotifications: () -> Unit = {},
    onOpenMedals: (() -> Unit)? = null,
    onOpenHighScores: (() -> Unit)? = null
) {
    var selectedTab by remember(visible) { mutableStateOf(SettingTab.SETTINGS) }
    var showWhatsNew by remember(visible) { mutableStateOf(false) }
    var showCredits by remember(visible) { mutableStateOf(false) }
    val consentState = rememberConsentDialogState(visible = visible)
    val context = LocalContext.current
    val playerId = remember(visible) {
        runCatching {
            context.getSharedPreferences("play_games_cloud_sync", Context.MODE_PRIVATE)
                .getString("player", null)
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    GameDialogOverlay(
        visible = visible && !showWhatsNew && !showCredits,
        onDismissRequest = onDismiss,
        dismissOnScrimClick = true
    ) {
        SettingDialogContent(
            musicEnabled = musicEnabled,
            soundEnabled = soundEnabled,
            hintEnabled = hintEnabled,
            hapticsEnabled = hapticsEnabled,
            reducedMotionEnabled = reducedMotionEnabled,
            colorAssistEnabled = colorAssistEnabled,
            selectedTab = selectedTab,
            onSelectTab = { selectedTab = it },
            onToggleMusic = onToggleMusic,
            onToggleSound = onToggleSound,
            onToggleHint = onToggleHint,
            onToggleHaptics = onToggleHaptics,
            onToggleReducedMotion = onToggleReducedMotion,
            onToggleColorAssist = onToggleColorAssist,
            notificationsEnabled = notificationsEnabled,
            onToggleNotifications = onToggleNotifications,
            adPrivacyOptionsRequired = consentState.privacyOptionsRequired,
            onOpenAdPrivacy = consentState.onOpenAdPrivacy,
            onOpenPrivacyPolicy = consentState.onOpenPrivacyPolicy,
            userId = playerId,
            versionName = BuildConfig.VERSION_NAME,
            onOpenWhatsNew = { showWhatsNew = true },
            onOpenCredits = { showCredits = true },
            onOpenMedals = onOpenMedals,
            onOpenHighScores = onOpenHighScores,
            onDismiss = onDismiss
        )
    }

    WhatsNewDialogOverlay(
        notes = if (visible && showWhatsNew) ReleaseNotesCatalog.forVersion() else null,
        onOk = { showWhatsNew = false }
    )

    CreditsDialogOverlay(
        visible = visible && showCredits,
        onClose = { showCredits = false }
    )
}

/**
 * Standalone Privacy & Consent + Privacy Policy modal overlay for direct entry points
 * (such as the home screen button).
 */
@Composable
fun PrivacyConsentDialogOverlay(
    visible: Boolean,
    onDismiss: () -> Unit
) {
    val consentState = rememberConsentDialogState(visible = visible)

    GameDialogOverlay(
        visible = visible,
        onDismissRequest = onDismiss,
        dismissOnScrimClick = true
    ) {
        PrivacyConsentDialogContent(
            adsEnabled = AdManager.ADS_ENABLED,
            adPrivacyOptionsRequired = consentState.privacyOptionsRequired,
            hasPrivacyPolicyUrl = ConsentManager.PRIVACY_POLICY_URL.isNotBlank(),
            onOpenAdPrivacy = consentState.onOpenAdPrivacy,
            onOpenPrivacyPolicy = consentState.onOpenPrivacyPolicy,
            onClose = onDismiss
        )
    }
}

private data class ConsentDialogState(
    val privacyOptionsRequired: Boolean,
    val onOpenAdPrivacy: () -> Unit,
    val onOpenPrivacyPolicy: () -> Unit
)

@Composable
private fun rememberConsentDialogState(visible: Boolean): ConsentDialogState {
    val context = LocalContext.current
    val privacyOptionsRequired by ConsentManager.privacyOptionsRequired.collectAsState()

    LaunchedEffect(visible) {
        if (visible) ConsentManager.refresh(context)
    }

    val privacyPolicyToast = stringResource(id = R.string.txt_privacy_policy_toast)
    val privacyPolicyCopied = stringResource(id = R.string.txt_privacy_policy_copied_fallback)
    val privacyPolicyError = stringResource(id = R.string.txt_privacy_policy_open_error)
    val adFormError = stringResource(id = R.string.txt_privacy_ad_form_error)

    val handlePrivacyPolicyClick = {
        if (ConsentManager.PRIVACY_POLICY_URL.isBlank()) {
            Toast.makeText(context, privacyPolicyToast, Toast.LENGTH_SHORT).show()
        } else {
            when (ConsentManager.openPrivacyPolicyWithFallback(context)) {
                ConsentManager.PrivacyPolicyOpenResult.OPENED -> Unit
                ConsentManager.PrivacyPolicyOpenResult.COPIED_FALLBACK ->
                    Toast.makeText(context, privacyPolicyCopied, Toast.LENGTH_LONG).show()
                ConsentManager.PrivacyPolicyOpenResult.FAILED ->
                    Toast.makeText(context, privacyPolicyError, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val handleOpenAdPrivacy = {
        val activity = context.findActivity()
        if (activity == null) {
            Toast.makeText(context, adFormError, Toast.LENGTH_SHORT).show()
        } else {
            ConsentManager.showPrivacyOptionsForm(activity) { error ->
                if (error != null) {
                    Toast.makeText(context, adFormError, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    return ConsentDialogState(
        privacyOptionsRequired = privacyOptionsRequired,
        onOpenAdPrivacy = handleOpenAdPrivacy,
        onOpenPrivacyPolicy = handlePrivacyPolicyClick
    )
}

@Composable
internal fun SettingDialogContent(
    musicEnabled: Boolean,
    soundEnabled: Boolean,
    @Suppress("UNUSED_PARAMETER") hintEnabled: Boolean,
    hapticsEnabled: Boolean,
    @Suppress("UNUSED_PARAMETER") reducedMotionEnabled: Boolean,
    @Suppress("UNUSED_PARAMETER") colorAssistEnabled: Boolean,
    onToggleMusic: () -> Unit,
    onToggleSound: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onToggleHint: () -> Unit,
    onToggleHaptics: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onToggleReducedMotion: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onToggleColorAssist: () -> Unit,
    onDismiss: () -> Unit,
    selectedTab: SettingTab = SettingTab.SETTINGS,
    onSelectTab: (SettingTab) -> Unit = {},
    adPrivacyOptionsRequired: Boolean = false,
    onOpenAdPrivacy: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    userId: String? = null,
    versionName: String = BuildConfig.VERSION_NAME,
    onOpenWhatsNew: () -> Unit = {},
    onOpenCredits: () -> Unit = {},
    onOpenMedals: (() -> Unit)? = null,
    onOpenHighScores: (() -> Unit)? = null,
    notificationsEnabled: Boolean = false,
    onToggleNotifications: () -> Unit = {}
) {
    val dimens = MonkeyPopTheme.dimens
    val cardWidth = compactDialogWidth(
        dimens.dialog.width,
        dimens.screenWidth,
        dimens.screenHeight
    )
    val stateImageSize = (cardWidth * 0.19f).coerceAtLeast(48.dp)
    val tabBodyMinHeight = stateImageSize + cardWidth * 0.11f
    val labelSize = (cardWidth.value * 0.048f).coerceIn(13f, 15f).sp

    val dialogTitle = when (selectedTab) {
        SettingTab.SETTINGS -> stringResource(id = R.string.txt_setting)
        SettingTab.HELP -> selectedTab.label
        SettingTab.LEADERBOARDS -> selectedTab.label
    }

    JungleDialogCard(
        title = dialogTitle,
        cardWidth = cardWidth,
        showCloseButton = true,
        onCloseClick = onDismiss,
        contentTopPadding = cardWidth * 0.21f,
        contentBottomPadding = cardWidth * 0.115f,
        contentHorizontalPadding = cardWidth * 0.105f,
        modifier = Modifier.popInEntrance(delayIndex = 0)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(cardWidth * 0.055f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SettingTabBar(
                selectedTab = selectedTab,
                onSelectTab = onSelectTab,
                tabHeight = (cardWidth * 0.145f).coerceIn(44.dp, 50.dp)
            )

            when (selectedTab) {
                SettingTab.SETTINGS -> {
                    val gridGap = (cardWidth * 0.036f).coerceIn(8.dp, 12.dp)
                    val tileIconSize = (cardWidth * 0.16f).coerceIn(44.dp, 54.dp)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(gridGap)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gridGap)
                        ) {
                            SettingToggleTile(
                                title = "Music",
                                enabled = musicEnabled,
                                drawableRes = if (musicEnabled) R.drawable.btn_music_on else R.drawable.btn_music_off,
                                iconSize = tileIconSize,
                                labelSize = labelSize,
                                delayIndex = 0,
                                onToggle = onToggleMusic,
                                modifier = Modifier.weight(1f)
                            )
                            SettingToggleTile(
                                title = "Sound",
                                enabled = soundEnabled,
                                drawableRes = if (soundEnabled) R.drawable.btn_sound_on else R.drawable.btn_sound_off,
                                iconSize = tileIconSize,
                                labelSize = labelSize,
                                delayIndex = 1,
                                onToggle = onToggleSound,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gridGap)
                        ) {
                            SettingToggleTile(
                                title = "Haptics",
                                enabled = hapticsEnabled,
                                drawableRes = if (hapticsEnabled) R.drawable.btn_haptic_on else R.drawable.btn_haptic_off,
                                iconSize = tileIconSize,
                                labelSize = labelSize,
                                delayIndex = 2,
                                onToggle = onToggleHaptics,
                                modifier = Modifier.weight(1f)
                            )
                            SettingToggleTile(
                                title = "Reminders",
                                enabled = notificationsEnabled,
                                drawableRes = if (notificationsEnabled) R.drawable.btn_bell_on else R.drawable.btn_bell_off,
                                iconSize = tileIconSize,
                                labelSize = labelSize,
                                delayIndex = 3,
                                onToggle = onToggleNotifications,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                SettingTab.HELP -> {
                    HelpTabContent(
                        cardWidth = cardWidth,
                        userId = userId,
                        versionName = versionName,
                        onOpenWhatsNew = onOpenWhatsNew,
                        onOpenCredits = onOpenCredits
                    )
                }
                SettingTab.LEADERBOARDS -> {
                    LeaderboardsTabContent(
                        cardWidth = cardWidth,
                        minHeight = tabBodyMinHeight,
                        onOpenMedals = onOpenMedals,
                        onOpenHighScores = onOpenHighScores
                    )
                }
            }

            if (selectedTab == SettingTab.SETTINGS) {
                val context = LocalContext.current
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .height(1.dp)
                            .background(Color(0xFFE4CFA0))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFFFFF59D),
                                        Color(0xFFFFD54F),
                                        Color(0xFFFFB300)
                                    )
                                )
                            )
                            .border(
                                width = 1.5.dp,
                                color = Color(0xFFB36B00),
                                shape = RoundedCornerShape(50)
                            )
                            .clickable(role = Role.Button) {
                                com.ravlal.monkeypop.services.review.InAppReviewManager.openPlayStoreListing(context)
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "★ Rate MonkeyPop",
                            fontFamily = BalooFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (cardWidth.value * 0.05f).coerceIn(13f, 16f).sp,
                            color = ConsentTitleColor
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (adPrivacyOptionsRequired) {
                            Text(
                                text = "Ad Privacy",
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (cardWidth.value * 0.044f).coerceIn(12f, 14f).sp,
                                color = ConsentMutedColor,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(role = Role.Button, onClick = onOpenAdPrivacy)
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                            Text(
                                text = "•",
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (cardWidth.value * 0.044f).coerceIn(12f, 14f).sp,
                                color = ConsentMutedColor.copy(alpha = 0.6f)
                            )
                        }
                        Text(
                            text = "Privacy Policy",
                            fontFamily = BalooFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (cardWidth.value * 0.044f).coerceIn(12f, 14f).sp,
                            color = ConsentMutedColor,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(role = Role.Button, onClick = onOpenPrivacyPolicy)
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            } else if (selectedTab == SettingTab.HELP) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "v$versionName",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (cardWidth.value * 0.044f).coerceIn(12f, 14f).sp,
                        color = ConsentTitleColor,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Developed with ♥ by Emandi Raviteja",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (cardWidth.value * 0.039f).coerceIn(11f, 13f).sp,
                        color = ConsentMutedColor,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun HelpTabContent(
    cardWidth: Dp,
    userId: String?,
    versionName: String,
    onOpenWhatsNew: () -> Unit,
    onOpenCredits: () -> Unit
) {
    val context = LocalContext.current
    val titleSize = (cardWidth.value * 0.056f).coerceIn(15f, 18f).sp
    val bodySize = (cardWidth.value * 0.045f).coerceIn(12f, 14f).sp
    val hasUserId = !userId.isNullOrBlank()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(cardWidth * 0.032f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ConsentRowFill)
                .border(1.5.dp, ConsentRowBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "How to Play",
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = titleSize,
                color = ConsentTitleColor
            )
            Text(
                text = "1. Aim & shoot to match 3+ same-color bubbles.\n" +
                    "2. Clear level goals before moves run out.\n" +
                    "3. Use boosters & bank shots for 3 stars!",
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = bodySize,
                lineHeight = bodySize * 1.35f,
                color = ConsentBodyColor
            )
        }

        // What's New quick entry so players can re-read release notes anytime
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFFFFBF0), ConsentRowFill)
                    )
                )
                .border(1.5.dp, ConsentRowBorder, RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onOpenWhatsNew)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFFFD84D), Color(0xFFE08B00))
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        color = Color(0xFF7A3E04).copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(19.dp)) {
                    val c = center
                    val r = size.minDimension * 0.44f
                    val path = Path().apply {
                        moveTo(c.x, c.y - r)
                        quadraticTo(c.x + r * 0.18f, c.y - r * 0.18f, c.x + r, c.y)
                        quadraticTo(c.x + r * 0.18f, c.y + r * 0.18f, c.x, c.y + r)
                        quadraticTo(c.x - r * 0.18f, c.y + r * 0.18f, c.x - r, c.y)
                        quadraticTo(c.x - r * 0.18f, c.y - r * 0.18f, c.x, c.y - r)
                        close()
                    }
                    drawPath(path = path, color = Color.White)
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "What's New",
                    fontFamily = BalooFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (bodySize.value + 1f).sp,
                    color = ConsentTitleColor,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    text = "See changes in v$versionName",
                    fontFamily = BalooFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (bodySize.value - 1.5f).coerceAtLeast(10.5f).sp,
                    color = ConsentMutedColor,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
            Text(
                text = "›",
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = ConsentTitleColor
            )
        }

        // Credits & Licenses entry for mandatory music & third-party attributions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFFFFBF0), ConsentRowFill)
                    )
                )
                .border(1.5.dp, ConsentRowBorder, RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onOpenCredits)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF42A5F5), Color(0xFF1E6BC4))
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        color = Color(0xFF0E3E78).copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                MusicNoteGlyph(color = Color.White, size = 18.dp)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "Credits & Licenses",
                    fontFamily = BalooFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (bodySize.value + 1f).sp,
                    color = ConsentTitleColor,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    text = "Music & asset credits",
                    fontFamily = BalooFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (bodySize.value - 1.5f).coerceAtLeast(10.5f).sp,
                    color = ConsentMutedColor,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
            Text(
                text = "›",
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = ConsentTitleColor
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ConsentBadgeBg)
                .border(1.dp, ConsentCardBorder, RoundedCornerShape(10.dp))
                .clickable(enabled = hasUserId, role = Role.Button) {
                    val id = userId ?: return@clickable
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("User ID", id))
                    Toast.makeText(context, "User ID copied", Toast.LENGTH_SHORT).show()
                }
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "User ID",
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = bodySize,
                color = ConsentTitleColor
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = userId?.takeIf { it.isNotBlank() } ?: "Not linked",
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (bodySize.value - 1f).coerceAtLeast(11f).sp,
                color = ConsentMutedColor,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}

@Composable
private fun LeaderboardsTabContent(
    cardWidth: Dp,
    minHeight: Dp,
    onOpenMedals: (() -> Unit)?,
    onOpenHighScores: (() -> Unit)?
) {
    val context = LocalContext.current
    val buttonHeight = (cardWidth * 0.175f).coerceIn(50.dp, 58.dp)
    val textSize = (cardWidth.value * 0.060f).coerceIn(16f, 19f).sp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(minHeight.coerceAtLeast(buttonHeight * 2 + 16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            JungleGlossyPillButton(
                style = JungleButtonStyle.ORANGE,
                onClick = {
                    if (onOpenMedals != null) {
                        onOpenMedals()
                    } else {
                        val activity = context.findActivity()
                        if (activity != null) {
                            PlayGamesStats.openAchievements(activity)
                        } else {
                            Toast.makeText(context, "Medals unavailable", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                height = buttonHeight,
                modifier = Modifier.fillMaxWidth(0.90f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AwardTabIcon(color = Color.White, modifier = Modifier.size(24.dp))
                    OutlinedBalooText(
                        text = "Medals",
                        fontSize = textSize,
                        fillColor = JungleButtonStyle.ORANGE.textColor,
                        outlineColor = JungleButtonStyle.ORANGE.textOutline,
                        outlineWidthDp = 2.dp
                    )
                }
            }

            JungleGlossyPillButton(
                style = JungleButtonStyle.GREEN,
                onClick = {
                    if (onOpenHighScores != null) {
                        onOpenHighScores()
                    } else {
                        val activity = context.findActivity()
                        if (activity != null) {
                            PlayGamesStats.openLeaderboard(activity)
                        } else {
                            Toast.makeText(context, "High Scores unavailable", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                height = buttonHeight,
                modifier = Modifier.fillMaxWidth(0.90f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TrophyTabIcon(color = Color.White, modifier = Modifier.size(24.dp))
                    OutlinedBalooText(
                        text = "High Scores",
                        fontSize = textSize,
                        fillColor = JungleButtonStyle.GREEN.textColor,
                        outlineColor = JungleButtonStyle.GREEN.textOutline,
                        outlineWidthDp = 2.dp
                    )
                }
            }
        }
    }
}

@Composable
internal fun TrophyTabIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cup = Path().apply {
            moveTo(w * 0.25f, h * 0.14f)
            lineTo(w * 0.75f, h * 0.14f)
            lineTo(w * 0.70f, h * 0.44f)
            cubicTo(w * 0.68f, h * 0.62f, w * 0.32f, h * 0.62f, w * 0.30f, h * 0.44f)
            close()
        }
        drawPath(cup, color = color)
        // Left & right handles
        drawArc(
            color = color,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.11f, h * 0.20f),
            size = Size(w * 0.19f, h * 0.24f),
            style = Stroke(width = w * 0.08f, cap = StrokeCap.Round)
        )
        drawArc(
            color = color,
            startAngle = 270f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.70f, h * 0.20f),
            size = Size(w * 0.19f, h * 0.24f),
            style = Stroke(width = w * 0.08f, cap = StrokeCap.Round)
        )
        // Stem and base
        drawRect(
            color = color,
            topLeft = Offset(w * 0.44f, h * 0.56f),
            size = Size(w * 0.12f, h * 0.18f)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.28f, h * 0.74f),
            size = Size(w * 0.44f, h * 0.13f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
    }
}

@Composable
private fun SettingTabBar(
    selectedTab: SettingTab,
    onSelectTab: (SettingTab) -> Unit,
    tabHeight: Dp
) {
    val trackShape = RoundedCornerShape(16.dp)
    val pillShape = RoundedCornerShape(12.dp)
    val activeFill = ConsentCardFill
    val activeBorder = ConsentRowBorder
    val activeTint = ConsentTitleColor
    val inactiveTint = ConsentMutedColor

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(trackShape)
            .background(ConsentBadgeBg)
            .border(1.5.dp, ConsentCardBorder, trackShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            val tint = if (isSelected) activeTint else inactiveTint
            val iconBg = if (isSelected) activeFill else ConsentBadgeBg
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(tabHeight)
                    .clip(pillShape)
                    .then(
                        if (isSelected) {
                            Modifier
                                .background(activeFill)
                                .border(1.5.dp, activeBorder, pillShape)
                        } else {
                            Modifier
                        }
                    )
                    .semantics {
                        contentDescription = tab.label
                        selected = isSelected
                    }
                    .clickable(role = Role.Tab) { onSelectTab(tab) },
                contentAlignment = Alignment.Center
            ) {
                when (tab) {
                    SettingTab.SETTINGS -> GearTabIcon(
                        color = tint,
                        holeColor = iconBg,
                        modifier = Modifier.size(24.dp)
                    )
                    SettingTab.HELP -> Text(
                        text = "?",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        color = tint
                    )
                    SettingTab.LEADERBOARDS -> AwardTabIcon(
                        color = tint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GearTabIcon(color: Color, holeColor: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = size.minDimension * 0.44f
        val innerR = size.minDimension * 0.30f
        val teeth = 8
        val path = Path()
        for (i in 0 until teeth * 2) {
            val angle = (i * Math.PI / teeth) - Math.PI / 2
            val r = if (i % 2 == 0) outerR else innerR * 1.12f
            val x = cx + (kotlin.math.cos(angle) * r).toFloat()
            val y = cy + (kotlin.math.sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = color)
        drawCircle(color = color, radius = innerR * 1.05f, center = Offset(cx, cy))
        drawCircle(
            color = holeColor,
            radius = size.minDimension * 0.14f,
            center = Offset(cx, cy)
        )
    }
}

@Composable
internal fun AwardTabIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val r = size.minDimension * 0.28f
        val cy = size.height * 0.34f
        val ribbon = Path().apply {
            moveTo(cx - r * 0.6f, cy + r * 0.7f)
            lineTo(cx - r * 0.75f, size.height * 0.92f)
            lineTo(cx - r * 0.15f, size.height * 0.78f)
            lineTo(cx, size.height * 0.92f)
            lineTo(cx + r * 0.15f, size.height * 0.78f)
            lineTo(cx + r * 0.75f, size.height * 0.92f)
            lineTo(cx + r * 0.6f, cy + r * 0.7f)
            close()
        }
        drawPath(ribbon, color = color)
        drawCircle(
            color = color,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = size.minDimension * 0.10f)
        )
        drawCircle(
            color = color,
            radius = r * 0.46f,
            center = Offset(cx, cy)
        )
    }
}

@Composable
internal fun PrivacyConsentDialogContent(
    adsEnabled: Boolean,
    adPrivacyOptionsRequired: Boolean,
    hasPrivacyPolicyUrl: Boolean,
    onOpenAdPrivacy: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onClose: () -> Unit
) {
    val dimens = MonkeyPopTheme.dimens
    val cardWidth = compactDialogWidth(
        dimens.dialog.width,
        dimens.screenWidth,
        dimens.screenHeight
    )
    val doneHeight = (cardWidth * 0.145f).coerceIn(48.dp, 56.dp)
    val buttonTextSize = (cardWidth.value * 0.064f).coerceIn(17f, 21f).sp
    val smallButtonHeight = 44.dp

    JungleDialogCard(
        title = stringResource(id = R.string.txt_privacy_consent),
        cardWidth = cardWidth,
        showCloseButton = true,
        onCloseClick = onClose,
        contentTopPadding = cardWidth * 0.18f,
        contentBottomPadding = cardWidth * 0.115f,
        contentHorizontalPadding = cardWidth * 0.10f,
        modifier = Modifier.popInEntrance(delayIndex = 0)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Advertising & Ad Privacy (official Google UMP form when required)
            ConsentInfoSectionCard(
                title = stringResource(id = R.string.txt_privacy_ads_title),
                body = stringResource(id = R.string.txt_privacy_ads_body),
                accentColor = AdsBlue,
                icon = { color -> MegaphoneGlyph(color = color, size = 16.dp) }
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                if (adPrivacyOptionsRequired) {
                    JungleGlossyPillButton(
                        style = JungleButtonStyle.BLUE,
                        onClick = onOpenAdPrivacy,
                        height = smallButtonHeight,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedBalooText(
                            text = stringResource(id = R.string.txt_ad_privacy_button),
                            fontSize = 15.sp,
                            fillColor = JungleButtonStyle.BLUE.textColor,
                            outlineColor = JungleButtonStyle.BLUE.textOutline,
                            outlineWidthDp = 2.dp
                        )
                    }
                } else {
                    val statusText = if (!adsEnabled) {
                        stringResource(id = R.string.txt_privacy_ads_disabled)
                    } else {
                        stringResource(id = R.string.txt_privacy_ads_not_required)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(ConsentBadgeBg)
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = statusText,
                            fontFamily = BalooFontFamily,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            color = ConsentTitleColor
                        )
                    }
                }
            }

            // 2. Diagnostics & Stability
            ConsentInfoSectionCard(
                title = stringResource(id = R.string.txt_privacy_diagnostics_title),
                body = stringResource(id = R.string.txt_privacy_diagnostics_body),
                accentColor = ShieldGreen,
                icon = { color -> ShieldGlyph(color = color, size = 16.dp) }
            )

            // 3. Cloud Progress
            ConsentInfoSectionCard(
                title = stringResource(id = R.string.txt_privacy_cloud_title),
                body = stringResource(id = R.string.txt_privacy_cloud_body),
                accentColor = CloudTeal,
                icon = { color -> CloudGlyph(color = color, size = 16.dp) }
            )

            // 4. Privacy Policy text link row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ConsentRowFill)
                    .border(BorderStroke(1.2.dp, ConsentRowBorder), RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onOpenPrivacyPolicy)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.txt_privacy_policy),
                        fontFamily = BalooFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ConsentTitleColor,
                        textDecoration = TextDecoration.Underline
                    )
                    if (!hasPrivacyPolicyUrl) {
                        Text(
                            text = stringResource(id = R.string.txt_privacy_policy_coming_soon),
                            fontFamily = BalooFontFamily,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            color = ConsentMutedColor
                        )
                    }
                }
                ChevronGlyph(color = ConsentTitleColor, size = 13.dp)
            }

            JungleGlossyPillButton(
                style = JungleButtonStyle.GREEN,
                onClick = onClose,
                height = doneHeight,
                modifier = Modifier
                    .fillMaxWidth(0.74f)
                    .padding(top = 2.dp)
            ) {
                OutlinedBalooText(
                    text = stringResource(id = R.string.txt_done),
                    fontSize = buttonTextSize,
                    fillColor = JungleButtonStyle.GREEN.textColor,
                    outlineColor = JungleButtonStyle.GREEN.textOutline,
                    outlineWidthDp = 2.5.dp
                )
            }
        }
    }
}

@Composable
private fun ConsentInfoSectionCard(
    title: String,
    body: String,
    accentColor: Color,
    icon: @Composable (Color) -> Unit,
    extraContent: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ConsentCardFill)
            .border(BorderStroke(1.dp, ConsentCardBorder), RoundedCornerShape(12.dp))
            .padding(horizontal = 11.dp, vertical = 7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                icon(accentColor)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                fontFamily = BalooFontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = ConsentTitleColor
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = body,
            fontFamily = BalooFontFamily,
            fontSize = 11.5.sp,
            lineHeight = 14.5.sp,
            color = ConsentBodyColor
        )
        if (extraContent != null) {
            extraContent()
        }
    }
}

@Composable
private fun ShieldGlyph(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val shield = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.88f, h * 0.24f)
            lineTo(w * 0.84f, h * 0.55f)
            quadraticTo(w * 0.78f, h * 0.80f, w * 0.5f, h * 0.94f)
            quadraticTo(w * 0.22f, h * 0.80f, w * 0.16f, h * 0.55f)
            lineTo(w * 0.12f, h * 0.24f)
            close()
        }
        drawPath(path = shield, color = color.copy(alpha = 0.22f))
        drawPath(
            path = shield,
            color = color,
            style = Stroke(width = w * 0.10f, join = StrokeJoin.Round)
        )
        val check = Path().apply {
            moveTo(w * 0.33f, h * 0.51f)
            lineTo(w * 0.46f, h * 0.64f)
            lineTo(w * 0.69f, h * 0.39f)
        }
        drawPath(
            path = check,
            color = color,
            style = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun CreditsDialogOverlay(
    visible: Boolean,
    onClose: () -> Unit
) {
    GameDialogOverlay(
        visible = visible,
        onDismissRequest = onClose,
        dismissOnScrimClick = true
    ) {
        CreditsDialogContent(onClose = onClose)
    }
}

private const val HAPPY_CHILDREN_URL =
    "https://soundcloud.com/fm_freemusic/happy-and-joyful-children-positive-and-upbeat-instrumental-background-music-free-download"
private const val CC_BY_3_URL = "https://creativecommons.org/licenses/by/3.0/"
private const val HAPPY_ADVENTURE_URL =
    "https://opengameart.org/content/happy-adventure-loop"
private const val CC0_1_URL = "https://creativecommons.org/publicdomain/zero/1.0/"
private const val MIXKIT_SFX_URL = "https://mixkit.co/free-sound-effects/"
private const val MIXKIT_LICENSE_URL = "https://mixkit.co/license/"
private const val ANIMALS_POP_URL = "https://github.com/natygames/animals-pop"
private const val GRAPH_BUBBLE_URL = "https://github.com/natygames/Graph-in-Bubble-Shooter"
private const val NATY_ENGINE_URL = "https://github.com/natygames/naty-engine"
private const val ANIMALS_POP_LICENSE_URL =
    "https://github.com/natygames/animals-pop/blob/master/LICENSE"
private const val NATY_ENGINE_LICENSE_URL =
    "https://github.com/natygames/naty-engine/blob/master/LICENSE"

@Composable
internal fun CreditsDialogContent(
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val dimens = MonkeyPopTheme.dimens
    val cardWidth = compactDialogWidth(
        dimens.dialog.width,
        dimens.screenWidth,
        dimens.screenHeight
    )
    val doneHeight = (cardWidth * 0.145f).coerceIn(48.dp, 56.dp)
    val buttonTextSize = (cardWidth.value * 0.064f).coerceIn(17f, 21f).sp

    fun openExternalUrl(url: String) {
        val opened = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
        if (!opened) {
            Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
        }
    }

    JungleDialogCard(
        title = "Credits & Licenses",
        cardWidth = cardWidth,
        showCloseButton = true,
        onCloseClick = onClose,
        contentTopPadding = cardWidth * 0.18f,
        contentBottomPadding = cardWidth * 0.115f,
        contentHorizontalPadding = cardWidth * 0.10f,
        modifier = Modifier.popInEntrance(delayIndex = 0)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val creditLinkColor = Color(0xFF0D47A1)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = (dimens.screenHeight * 0.60f).coerceIn(320.dp, 560.dp))
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            ConsentInfoSectionCard(
                title = "Menu Music",
                body = "\"Happy And Joyful Children\"\n" +
                    "by Oleg Mazur (Free Music / fm_freemusic)\n" +
                    "Licensed under Creative Commons: By Attribution 3.0 (CC BY 3.0).",
                accentColor = AdsBlue,
                icon = { color -> MusicNoteGlyph(color = color, size = 16.dp) }
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Track Source",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = creditLinkColor,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) { openExternalUrl(HAPPY_CHILDREN_URL) }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                    )
                    Text(
                        text = "CC BY 3.0 License",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = creditLinkColor,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) { openExternalUrl(CC_BY_3_URL) }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            ConsentInfoSectionCard(
                title = "Gameplay Music",
                body = "\"Happy Adventure (Loop)\"\n" +
                    "by TinyWorlds (OpenGameArt.org)\n" +
                    "Licensed under CC0 1.0 Public Domain.",
                accentColor = AdsBlue,
                icon = { color -> MusicNoteGlyph(color = color, size = 16.dp) }
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Track Source",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = creditLinkColor,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) { openExternalUrl(HAPPY_ADVENTURE_URL) }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                    )
                    Text(
                        text = "CC0 1.0 License",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = creditLinkColor,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) { openExternalUrl(CC0_1_URL) }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            ConsentInfoSectionCard(
                title = "Sound Effects",
                body = "Game sound effects from Mixkit (mixkit.co)\n" +
                    "Used under the Mixkit Sound Effects Free License.",
                accentColor = AdsBlue,
                icon = { color -> MusicNoteGlyph(color = color, size = 16.dp) }
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mixkit SFX",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = creditLinkColor,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) { openExternalUrl(MIXKIT_SFX_URL) }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                    )
                    Text(
                        text = "License",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = creditLinkColor,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) { openExternalUrl(MIXKIT_LICENSE_URL) }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            ConsentInfoSectionCard(
                title = "Open Source Licenses",
                body = "animals-pop & Graph-in-Bubble-Shooter\n" +
                    "Copyright (c) 2022 Oscar Liang (MIT License)\n" +
                    "naty-engine\n" +
                    "Copyright (c) 2022 NativeGame (MIT License)",
                accentColor = AdsBlue,
                icon = { color -> ShieldGlyph(color = color, size = 16.dp) }
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "animals-pop",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = creditLinkColor,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) { openExternalUrl(ANIMALS_POP_URL) }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                    Text(
                        text = "MIT License",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = creditLinkColor,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) { openExternalUrl(ANIMALS_POP_LICENSE_URL) }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Graph-in-Bubble-Shooter",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = creditLinkColor,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) { openExternalUrl(GRAPH_BUBBLE_URL) }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "naty-engine",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = creditLinkColor,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) { openExternalUrl(NATY_ENGINE_URL) }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                    Text(
                        text = "MIT License",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = creditLinkColor,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) { openExternalUrl(NATY_ENGINE_LICENSE_URL) }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
            }

            Spacer(modifier = Modifier.height(4.dp))
            JungleGlossyPillButton(
                style = JungleButtonStyle.GREEN,
                onClick = onClose,
                height = doneHeight,
                modifier = Modifier.fillMaxWidth(0.72f)
            ) {
                OutlinedBalooText(
                    text = stringResource(id = R.string.txt_done),
                    fontSize = buttonTextSize,
                    fillColor = JungleButtonStyle.GREEN.textColor,
                    outlineColor = JungleButtonStyle.GREEN.textOutline,
                    outlineWidthDp = 2.dp
                )
            }
        }
    }
}

@Composable
private fun MusicNoteGlyph(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.11f
        // Beamed pair of eighth notes
        drawLine(
            color = color,
            start = Offset(w * 0.44f, h * 0.72f),
            end = Offset(w * 0.44f, h * 0.18f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w * 0.80f, h * 0.62f),
            end = Offset(w * 0.80f, h * 0.12f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w * 0.44f, h * 0.20f),
            end = Offset(w * 0.80f, h * 0.12f),
            strokeWidth = stroke * 1.2f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = color,
            radius = w * 0.15f,
            center = Offset(w * 0.31f, h * 0.74f)
        )
        drawCircle(
            color = color,
            radius = w * 0.15f,
            center = Offset(w * 0.67f, h * 0.64f)
        )
    }
}

@Composable
private fun MegaphoneGlyph(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cone = Path().apply {
            moveTo(w * 0.16f, h * 0.40f)
            lineTo(w * 0.36f, h * 0.40f)
            lineTo(w * 0.76f, h * 0.18f)
            lineTo(w * 0.76f, h * 0.76f)
            lineTo(w * 0.36f, h * 0.56f)
            lineTo(w * 0.16f, h * 0.56f)
            close()
        }
        drawPath(path = cone, color = color.copy(alpha = 0.22f))
        drawPath(
            path = cone,
            color = color,
            style = Stroke(width = w * 0.09f, join = StrokeJoin.Round)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.24f, h * 0.56f),
            size = Size(w * 0.12f, h * 0.26f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        drawArc(
            color = color,
            startAngle = -50f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(w * 0.76f, h * 0.31f),
            size = Size(w * 0.16f, h * 0.34f),
            style = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun CloudGlyph(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawCircle(color = color.copy(alpha = 0.25f), radius = w * 0.22f, center = Offset(w * 0.32f, h * 0.56f))
        drawCircle(color = color.copy(alpha = 0.25f), radius = w * 0.26f, center = Offset(w * 0.52f, h * 0.44f))
        drawCircle(color = color.copy(alpha = 0.25f), radius = w * 0.20f, center = Offset(w * 0.70f, h * 0.58f))
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.16f, h * 0.52f),
            size = Size(w * 0.68f, h * 0.26f),
            cornerRadius = CornerRadius(h * 0.13f, h * 0.13f)
        )
        drawCircle(color = color, radius = w * 0.17f, center = Offset(w * 0.34f, h * 0.52f))
        drawCircle(color = color, radius = w * 0.22f, center = Offset(w * 0.54f, h * 0.42f))
        drawCircle(color = color, radius = w * 0.15f, center = Offset(w * 0.70f, h * 0.54f))
    }
}

@Composable
private fun ChevronGlyph(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.32f, h * 0.18f)
            lineTo(w * 0.68f, h * 0.50f)
            lineTo(w * 0.32f, h * 0.82f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = w * 0.16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun SettingToggleTile(
    title: String,
    enabled: Boolean,
    drawableRes: Int,
    iconSize: Dp,
    labelSize: androidx.compose.ui.unit.TextUnit,
    delayIndex: Int,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tileShape = RoundedCornerShape(18.dp)
    val bgBrush = if (enabled) {
        Brush.verticalGradient(listOf(Color(0xFFFFFCEB), Color(0xFFFFEFC2)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFF3E6CA), Color(0xFFE9D9B8)))
    }
    val borderColor = if (enabled) Color(0xFFD39F4E) else Color(0xFFCBB68E)

    Box(
        modifier = modifier
            .clip(tileShape)
            .background(bgBrush)
            .border(width = 1.5.dp, color = borderColor, shape = tileShape)
            .clickable(role = Role.Switch, onClick = onToggle)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .popInEntrance(delayIndex = delayIndex)
    ) {
        // Corner status indicator dot for quick peripheral scanning.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(8.dp)
                .clip(RoundedCornerShape(50))
                .background(if (enabled) ShieldGreen else ConsentMutedColor.copy(alpha = 0.45f))
                .border(
                    width = 1.dp,
                    color = if (enabled) Color(0xFF1E6D0A) else Color.Transparent,
                    shape = RoundedCornerShape(50)
                )
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            BounceImageButton(
                drawableRes = drawableRes,
                contentDescription = "$title ${if (enabled) "on" else "off"}",
                onClick = onToggle,
                modifier = Modifier.size(iconSize)
            )
            Text(
                text = title,
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = labelSize,
                color = if (enabled) ConsentTitleColor else ConsentMutedColor,
                maxLines = 1
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (enabled) ShieldGreen.copy(alpha = 0.16f)
                        else ConsentMutedColor.copy(alpha = 0.12f)
                    )
                    .padding(horizontal = 8.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (enabled) "ON" else "OFF",
                    fontFamily = BalooFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp,
                    color = if (enabled) ShieldGreen else ConsentMutedColor
                )
            }
        }
    }
}

@Preview(name = "Settings Dialog")
@Composable
private fun SettingDialogPreview() {
    MonkeyPopTheme {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            SettingDialogContent(
                musicEnabled = true,
                soundEnabled = false,
                hintEnabled = true,
                hapticsEnabled = false,
                reducedMotionEnabled = false,
                colorAssistEnabled = false,
                notificationsEnabled = true,
                onToggleMusic = {},
                onToggleSound = {},
                onToggleHint = {},
                onToggleHaptics = {},
                onToggleReducedMotion = {},
                onToggleColorAssist = {},
                onToggleNotifications = {},
                onDismiss = {}
            )
        }
    }
}

@Preview(name = "Settings - Help Tab")
@Composable
private fun SettingHelpTabPreview() {
    MonkeyPopTheme {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            SettingDialogContent(
                musicEnabled = true,
                soundEnabled = false,
                hintEnabled = true,
                hapticsEnabled = true,
                reducedMotionEnabled = false,
                colorAssistEnabled = false,
                selectedTab = SettingTab.HELP,
                userId = "a_1234567890abcdef",
                versionName = "1.0.0.13",
                onToggleMusic = {},
                onToggleSound = {},
                onToggleHint = {},
                onToggleHaptics = {},
                onToggleReducedMotion = {},
                onToggleColorAssist = {},
                onDismiss = {}
            )
        }
    }
}

@Preview(name = "Credits & Licenses Dialog")
@Composable
private fun CreditsDialogPreview() {
    MonkeyPopTheme {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CreditsDialogContent(onClose = {})
        }
    }
}

@Preview(name = "Settings - Leaderboards Tab")
@Composable
private fun SettingLeaderboardsTabPreview() {
    MonkeyPopTheme {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            SettingDialogContent(
                musicEnabled = true,
                soundEnabled = false,
                hintEnabled = true,
                hapticsEnabled = true,
                reducedMotionEnabled = false,
                colorAssistEnabled = false,
                selectedTab = SettingTab.LEADERBOARDS,
                onToggleMusic = {},
                onToggleSound = {},
                onToggleHint = {},
                onToggleHaptics = {},
                onToggleReducedMotion = {},
                onToggleColorAssist = {},
                onDismiss = {}
            )
        }
    }
}

@Preview(name = "Privacy & Consent (Ad Privacy Button)")
@Composable
private fun PrivacyConsentRequiredPreview() {
    MonkeyPopTheme {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            PrivacyConsentDialogContent(
                adsEnabled = true,
                adPrivacyOptionsRequired = true,
                hasPrivacyPolicyUrl = false,
                onOpenAdPrivacy = {},
                onOpenPrivacyPolicy = {},
                onClose = {}
            )
        }
    }
}

@Preview(name = "Privacy & Consent (Standard)")
@Composable
private fun PrivacyConsentStandardPreview() {
    MonkeyPopTheme {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            PrivacyConsentDialogContent(
                adsEnabled = false,
                adPrivacyOptionsRequired = false,
                hasPrivacyPolicyUrl = false,
                onOpenAdPrivacy = {},
                onOpenPrivacyPolicy = {},
                onClose = {}
            )
        }
    }
}
