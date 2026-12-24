package com.ravlal.monkeypop.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier

private val MonkeyPopColorScheme = lightColorScheme(
    primary = Purple500,
    onPrimary = White,
    secondary = Teal200,
    onSecondary = Black,
    background = White,
    onBackground = Brown,
    surface = White,
    onSurface = Brown
)

object MonkeyPopTheme {
    val dimens: MonkeyPopDimens
        @Composable
        @ReadOnlyComposable
        get() = LocalMonkeyPopDimens.current
}

/**
 * Root theme for MonkeyPop Compose screens.
 * Measures the actual device/window height and width and provides responsive
 * sizes for fonts, buttons, images, dialogs, and spacing via [MonkeyPopTheme.dimens].
 */
@Composable
fun MonkeyPopTheme(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    ProvideMonkeyPopResponsive(modifier = modifier) {
        val dimens = MonkeyPopTheme.dimens
        val typography = rememberMonkeyPopTypography(dimens)
        MaterialTheme(
            colorScheme = MonkeyPopColorScheme,
            typography = typography,
            content = content
        )
    }
}
