package com.ravlal.monkeypop.ui.dialogs

import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.services.ads.AdManager
import com.ravlal.monkeypop.services.ads.ConsentManager
import com.ravlal.monkeypop.services.ads.findActivity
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
    onDismiss: () -> Unit
) {
    GameDialogOverlay(
        visible = visible,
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
            onToggleMusic = onToggleMusic,
            onToggleSound = onToggleSound,
            onToggleHint = onToggleHint,
            onToggleHaptics = onToggleHaptics,
            onToggleReducedMotion = onToggleReducedMotion,
            onToggleColorAssist = onToggleColorAssist,
            onDismiss = onDismiss
        )
    }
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
    @Suppress("UNUSED_PARAMETER") hapticsEnabled: Boolean,
    @Suppress("UNUSED_PARAMETER") reducedMotionEnabled: Boolean,
    @Suppress("UNUSED_PARAMETER") colorAssistEnabled: Boolean,
    onToggleMusic: () -> Unit,
    onToggleSound: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onToggleHint: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onToggleHaptics: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onToggleReducedMotion: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onToggleColorAssist: () -> Unit,
    onDismiss: () -> Unit
) {
    val dimens = MonkeyPopTheme.dimens
    val cardWidth = compactDialogWidth(
        dimens.dialog.width,
        dimens.screenWidth,
        dimens.screenHeight
    )
    val stateImageSize = cardWidth * 0.25f
    val doneHeight = (cardWidth * 0.17f).coerceIn(48.dp, 62.dp)
    val buttonTextSize = (cardWidth.value * 0.075f).coerceIn(19f, 24f).sp

    JungleDialogCard(
        title = stringResource(id = R.string.txt_setting),
        cardWidth = cardWidth,
        contentTopPadding = cardWidth * 0.18f,
        contentBottomPadding = cardWidth * 0.115f,
        contentHorizontalPadding = cardWidth * 0.10f,
        modifier = Modifier.popInEntrance(delayIndex = 0)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(cardWidth * 0.04f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = cardWidth * 0.02f),
                horizontalArrangement = Arrangement.spacedBy(
                    cardWidth * 0.12f,
                    Alignment.CenterHorizontally
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BounceImageButton(
                    drawableRes = if (musicEnabled) R.drawable.btn_music_on else R.drawable.btn_music_off,
                    contentDescription = "Music ${if (musicEnabled) "on" else "off"}",
                    onClick = onToggleMusic,
                    modifier = Modifier
                        .size(stateImageSize)
                        .popInEntrance(delayIndex = 0)
                )
                BounceImageButton(
                    drawableRes = if (soundEnabled) R.drawable.btn_sound_on else R.drawable.btn_sound_off,
                    contentDescription = "Sound ${if (soundEnabled) "on" else "off"}",
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(stateImageSize)
                        .popInEntrance(delayIndex = 1)
                )
            }

            JungleGlossyPillButton(
                style = JungleButtonStyle.GREEN,
                onClick = onDismiss,
                height = doneHeight,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .popInEntrance(delayIndex = 2)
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
        showCloseButton = false,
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
                hapticsEnabled = true,
                reducedMotionEnabled = false,
                colorAssistEnabled = false,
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
