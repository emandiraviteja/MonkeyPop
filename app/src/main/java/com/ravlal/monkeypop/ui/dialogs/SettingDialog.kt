package com.ravlal.monkeypop.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.ui.components.BounceImageButton
import com.ravlal.monkeypop.ui.components.GameDialogOverlay
import com.ravlal.monkeypop.ui.components.popInEntrance
import com.ravlal.monkeypop.ui.theme.BalooFontFamily
import com.ravlal.monkeypop.ui.theme.MonkeyPopTheme

/**
 * Compose replacement for legacy SettingDialog (dialog_setting.xml).
 * Smoothly animates the dialog card and uses the jungle music/sound state artwork.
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

@Composable
internal fun SettingDialogContent(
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
    val dimens = MonkeyPopTheme.dimens
    val cardWidth = compactDialogWidth(
        dimens.dialog.width,
        dimens.screenWidth, dimens.screenHeight
    )
    val stateImageSize = cardWidth * 0.25f
    val doneHeight = cardWidth * 0.17f
    val buttonTextSize = (cardWidth.value * 0.075f).coerceIn(19f, 24f).sp

    JungleDialogCard(
        title = stringResource(id = R.string.txt_setting),
        cardWidth = cardWidth,
        contentTopPadding = cardWidth * 0.17f,
        contentBottomPadding = cardWidth * 0.10f,
        contentHorizontalPadding = cardWidth * 0.09f,
        modifier = Modifier.popInEntrance(delayIndex = 0)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(cardWidth * 0.035f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = cardWidth * 0.025f),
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
                    .align(Alignment.CenterHorizontally)
                    .popInEntrance(delayIndex = 2)
            ) {
                OutlinedBalooText(
                    text = "Done",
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
private fun SettingToggleRow(label: String, checked: Boolean, onToggle: () -> Unit, textSize: androidx.compose.ui.unit.TextUnit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontFamily = BalooFontFamily, fontSize = textSize * 0.78f)
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            modifier = Modifier.semantics {
                contentDescription = label
                stateDescription = if (checked) "On" else "Off"
            }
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
