package com.ravlal.monkeypop.ui.theme

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min

/**
 * Window size buckets for adaptive layouts (phones, foldables, tablets, landscape).
 */
enum class WindowSizeClass {
    COMPACT,   // Narrow/standard phones (< 600dp width)
    MEDIUM,    // Large foldables / small tablets (600dp..839dp width)
    EXPANDED   // Tablets / large landscape (>= 840dp width)
}

/**
 * Reference phone baseline matching the original values/dimen.xml design.
 * Scaling smoothly follows the original 1.0 (phone) : 1.3 (large) : 1.8 (tablet) ratios.
 */
private const val BASE_WIDTH_DP = 360f
private const val BASE_HEIGHT_DP = 780f
private const val MIN_UI_SCALE = 0.78f
private const val MAX_UI_SCALE = 1.85f
private const val MIN_TEXT_SCALE = 0.82f
private const val MAX_TEXT_SCALE = 1.80f
private const val MAX_SYSTEM_FONT_SCALE = 1.25f

/**
 * Game board aspect ratio used on wide screens/tablets (matches layout-sw600dp/fragment_game.xml).
 */
private const val GAME_BOARD_ASPECT_RATIO = 0.5f // 1:2 (width : height)

@Immutable
data class MonkeyPopTextSizes(
    val dialogTitle: TextUnit,
    val dialogSmall: TextUnit,
    val dialogScore: TextUnit,
    val state: TextUnit,
    val booster: TextUnit,
    val switchMove: TextUnit,
    val level: TextUnit,
    val tutorial: TextUnit,
    val lives: TextUnit,
    val productName: TextUnit,
    val version: TextUnit
)

@Immutable
data class MonkeyPopButtonSizes(
    val width: Dp,
    val smallWidth: Dp,
    val round: Dp,
    val level: Dp,
    val wheel: Dp,
    val booster: Dp,
    val boosterBadge: Dp,
    val switchBubble: Dp,
    val shopWidth: Dp,
    val startHeight: Dp,
    val priceWidth: Dp,
    val playWidth: Dp,
    val minTouchTarget: Dp
)

@Immutable
data class MonkeyPopImageSizes(
    val leaf: Dp,
    val character: Dp,
    val dialogBg: Dp,
    val star: Dp,
    val starSmall: Dp,
    val levelStar: Dp,
    val tutorial: Dp,
    val productWidth: Dp,
    val productHeight: Dp,
    val boosterPreview: Dp,
    val logoBg: Dp,
    val logoWidth: Dp,
    val logoCharacter: Dp,
    val wheel: Dp,
    val wheelAxis: Dp,
    val wheelPointer: Dp,
    val stateBarHeight: Dp,
    val stateBoardHeight: Dp,
    val progressBarHeight: Dp,
    val progressBarStarHeight: Dp
)

@Immutable
data class MonkeyPopDialogSizes(
    val width: Dp,
    val wideWidth: Dp,
    val maxHeight: Dp
)

@Immutable
data class MonkeyPopSpacing(
    val xs: Dp,
    val sm: Dp,
    val md: Dp,
    val lg: Dp,
    val overlap: Dp
)

@Immutable
data class MonkeyPopDimens(
    val screenWidth: Dp,
    val screenHeight: Dp,
    val windowSizeClass: WindowSizeClass,
    val isLandscape: Boolean,
    val isTablet: Boolean,
    val isCompactHeight: Boolean,
    val uiScale: Float,
    val textScale: Float,
    val spacingScale: Float,
    val gameBoardWidth: Dp,
    val gameBoardHeight: Dp,
    val text: MonkeyPopTextSizes,
    val button: MonkeyPopButtonSizes,
    val image: MonkeyPopImageSizes,
    val dialog: MonkeyPopDialogSizes,
    val spacing: MonkeyPopSpacing
) {
    /** Scale any custom Dp relative to the 360x780 baseline. */
    fun scaledDp(baseDp: Float): Dp = (baseDp * uiScale).dp

    /** Scale any custom spacing Dp relative to the 360x780 baseline. */
    fun scaledSpacing(baseDp: Float): Dp = (baseDp * spacingScale).dp

    /** Scale any custom text size relative to the 360x780 baseline. */
    fun scaledSp(baseSp: Float): TextUnit = (baseSp * textScale).sp

    /** Width constrained safely to a fraction of the current screen width and an optional cap. */
    fun constrainedWidth(fraction: Float, maxWidth: Dp = Dp.Unspecified): Dp {
        val candidate = screenWidth * fraction
        return if (maxWidth != Dp.Unspecified && candidate > maxWidth) maxWidth else candidate
    }
}

/**
 * Computes responsive dimensions directly from actual container width and height.
 * Works identically on small/tall phones, foldables, tablets, split-screen, and previews.
 */
fun calculateMonkeyPopDimens(
    screenWidth: Dp,
    screenHeight: Dp,
    systemFontScale: Float = 1f
): MonkeyPopDimens {
    val widthDp = screenWidth.value.coerceAtLeast(240f)
    val heightDp = screenHeight.value.coerceAtLeast(320f)
    val isLandscape = widthDp > heightDp
    val smallestWidthDp = min(widthDp, heightDp)
    val isTablet = smallestWidthDp >= 600f
    val isCompactHeight = heightDp < 620f

    val windowSizeClass = when {
        widthDp >= 840f -> WindowSizeClass.EXPANDED
        widthDp >= 600f -> WindowSizeClass.MEDIUM
        else -> WindowSizeClass.COMPACT
    }

    val widthScale = widthDp / BASE_WIDTH_DP
    val heightScale = heightDp / BASE_HEIGHT_DP
    val rawScale = min(widthScale, heightScale)

    // Phones need more breathing room than a proportional tablet-sized layout.
    val compactFactor = (0.88f + ((widthDp - 320f) / 100f) * 0.12f).coerceIn(0.88f, 1f)
    val uiScale = rawScale.coerceIn(MIN_UI_SCALE, MAX_UI_SCALE) * compactFactor
    val spacingScale = rawScale.coerceIn(MIN_UI_SCALE, MAX_UI_SCALE) * compactFactor

    // Keep text readable while preventing huge OS font-scale settings from clipping game HUD/buttons.
    val safeFontFactor = if (systemFontScale > MAX_SYSTEM_FONT_SCALE) {
        MAX_SYSTEM_FONT_SCALE / systemFontScale
    } else {
        1f
    }
    val textScale = (rawScale * safeFontFactor).coerceIn(MIN_TEXT_SCALE, MAX_TEXT_SCALE)

    fun dpScaled(base: Float): Dp = (base * uiScale).dp
    fun spaceScaled(base: Float): Dp = (base * spacingScale).dp
    fun spScaled(base: Float): TextUnit = (base * textScale).sp
    fun touchScaled(base: Float): Dp = dpScaled(base).coerceAtLeast(48.dp)

    val stateBarHeight = dpScaled(70f)
    val availableBoardHeight = (heightDp - stateBarHeight.value).coerceAtLeast(240f)

    // Match layout-sw600dp/fragment_game.xml: full width on portrait phones, centered 1:2 on tablets/landscape.
    val useCenteredBoard = isTablet || isLandscape
    val gameBoardWidthDp = if (useCenteredBoard) {
        min(widthDp, availableBoardHeight * GAME_BOARD_ASPECT_RATIO)
    } else {
        widthDp
    }
    val gameBoardHeightDp = availableBoardHeight

    val maxDialogWidth = (widthDp * 0.90f).coerceAtMost(560f)
    val dialogWidth = (300f * uiScale).coerceAtMost(maxDialogWidth).dp
    val dialogWideWidth = (330f * uiScale).coerceAtMost(maxDialogWidth).dp
    val maxDialogHeight = (heightDp * 0.88f).dp

    return MonkeyPopDimens(
        screenWidth = screenWidth,
        screenHeight = screenHeight,
        windowSizeClass = windowSizeClass,
        isLandscape = isLandscape,
        isTablet = isTablet,
        isCompactHeight = isCompactHeight,
        uiScale = uiScale,
        textScale = textScale,
        spacingScale = spacingScale,
        gameBoardWidth = gameBoardWidthDp.dp,
        gameBoardHeight = gameBoardHeightDp.dp,
        text = MonkeyPopTextSizes(
            dialogTitle = spScaled(35f),
            dialogSmall = spScaled(30f),
            dialogScore = spScaled(40f),
            state = spScaled(17f),
            booster = spScaled(17f),
            switchMove = spScaled(30f),
            level = spScaled(22f),
            tutorial = spScaled(22f),
            lives = spScaled(25f),
            productName = spScaled(15f),
            version = spScaled(15f)
        ),
        button = MonkeyPopButtonSizes(
            width = dpScaled(160f),
            smallWidth = dpScaled(120f),
            round = touchScaled(50f),
            level = touchScaled(50f),
            wheel = touchScaled(70f),
            booster = touchScaled(60f),
            boosterBadge = dpScaled(25f),
            switchBubble = dpScaled(80f),
            shopWidth = dpScaled(100f),
            startHeight = dpScaled(100f),
            priceWidth = dpScaled(90f),
            playWidth = dpScaled(130f),
            minTouchTarget = 48.dp
        ),
        image = MonkeyPopImageSizes(
            leaf = dpScaled(180f),
            character = dpScaled(300f),
            dialogBg = (350f * uiScale).coerceAtMost(widthDp * 0.96f).dp,
            star = dpScaled(100f),
            starSmall = dpScaled(75f),
            levelStar = dpScaled(40f),
            tutorial = dpScaled(200f),
            productWidth = (250f * uiScale).coerceAtMost(dialogWidth.value * 0.92f).dp,
            productHeight = dpScaled(60f),
            boosterPreview = dpScaled(200f),
            logoBg = dpScaled(300f),
            logoWidth = (350f * uiScale).coerceAtMost(widthDp * 0.94f).dp,
            logoCharacter = dpScaled(250f),
            wheel = (300f * uiScale).coerceAtMost(widthDp * 0.86f).dp,
            wheelAxis = dpScaled(70f),
            wheelPointer = dpScaled(40f),
            stateBarHeight = stateBarHeight,
            stateBoardHeight = dpScaled(50f),
            progressBarHeight = dpScaled(10f),
            progressBarStarHeight = dpScaled(15f)
        ),
        dialog = MonkeyPopDialogSizes(
            width = dialogWidth,
            wideWidth = dialogWideWidth,
            maxHeight = maxDialogHeight
        ),
        spacing = MonkeyPopSpacing(
            xs = spaceScaled(5f),
            sm = spaceScaled(10f),
            md = spaceScaled(20f),
            lg = spaceScaled(30f),
            overlap = spaceScaled(-30f)
        )
    )
}

val LocalMonkeyPopDimens = staticCompositionLocalOf<MonkeyPopDimens> {
    calculateMonkeyPopDimens(
        screenWidth = BASE_WIDTH_DP.dp,
        screenHeight = BASE_HEIGHT_DP.dp,
        systemFontScale = 1f
    )
}

/**
 * Measures the available screen/window bounds and provides [LocalMonkeyPopDimens] to its subtree.
 */
@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun ProvideMonkeyPopResponsive(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val dimens = remember(maxWidth, maxHeight, density.fontScale) {
            calculateMonkeyPopDimens(
                screenWidth = maxWidth,
                screenHeight = maxHeight,
                systemFontScale = density.fontScale
            )
        }
        CompositionLocalProvider(LocalMonkeyPopDimens provides dimens) {
            content()
        }
    }
}

/** Convenient accessor for the active responsive tokens inside any Composable. */
val MonkeyPopDimensCurrent: MonkeyPopDimens
    @Composable
    @ReadOnlyComposable
    get() = LocalMonkeyPopDimens.current
