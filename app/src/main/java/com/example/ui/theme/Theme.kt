package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val NavayarDarkColorScheme = darkColorScheme(
    primary = TurquoisePrimary,
    onPrimary = OnTurquoise,
    primaryContainer = TurquoiseContainer,
    onPrimaryContainer = TurquoiseBright,
    secondary = GoldAccent,
    onSecondary = OnGold,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = GoldBright,
    tertiary = TurquoiseBright,
    onTertiary = OnTurquoise,
    background = LapisNight,
    onBackground = ParchmentText,
    surface = IndigoSurface,
    onSurface = ParchmentText,
    surfaceVariant = TileSurface,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = LapisNight,
    surfaceContainerLow = LapisDeep,
    surfaceContainer = IndigoSurface,
    surfaceContainerHigh = TileSurface,
    surfaceContainerHighest = TileSurfaceHigh,
    outline = LapisBorder,
    outlineVariant = SubtleDivider,
    error = RubyError,
    onError = ParchmentText
)

val NavayarShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NavayarTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = NavayarDarkColorScheme,
            typography = NavayarTypography,
            shapes = NavayarShapes,
            content = content
        )
    }
}
