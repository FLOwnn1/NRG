package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

val LocalIsTvTheme = compositionLocalOf { false }

private val MobileEmeraldColorScheme = darkColorScheme(
    primary = BroadcastSky,
    onPrimary = OnPrimaryDark,
    primaryContainer = BroadcastBlue,
    onPrimaryContainer = TextPrimary,
    secondary = FlameAmber,
    onSecondary = OnPrimaryDark,
    secondaryContainer = ElevatedSurface,
    onSecondaryContainer = TextPrimary,
    tertiary = LiveCrimson,
    onTertiary = TextPrimary,
    tertiaryContainer = LiveCrimsonDark,
    onTertiaryContainer = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = NightNavyBg,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = ElevatedSurface,
    surfaceContainerHighest = HighSurface,
    outline = HairlineBorder,
    outlineVariant = ColorTokens.MobileSubtleDivider,
    error = LiveCrimson,
    onError = TextPrimary,
)

private val TvCinemaColorScheme = darkColorScheme(
    primary = TvElectricCyan,
    onPrimary = TvOnPrimaryDark,
    primaryContainer = TvSapphire,
    onPrimaryContainer = TvTextPrimary,
    secondary = TvGoldAccent,
    onSecondary = TvOnPrimaryDark,
    secondaryContainer = TvElevatedSurface,
    onSecondaryContainer = TvTextPrimary,
    tertiary = LiveCrimson,
    onTertiary = TvTextPrimary,
    tertiaryContainer = LiveCrimsonDark,
    onTertiaryContainer = TvTextPrimary,
    background = TvMidnightBg,
    onBackground = TvTextPrimary,
    surface = TvCardSurface,
    onSurface = TvTextPrimary,
    surfaceVariant = TvElevatedSurface,
    onSurfaceVariant = TvTextSecondary,
    surfaceContainerLowest = TvMidnightBg,
    surfaceContainerLow = TvDockBg,
    surfaceContainer = TvCardSurface,
    surfaceContainerHigh = TvElevatedSurface,
    surfaceContainerHighest = TvHighSurface,
    outline = TvBorder,
    outlineVariant = TvSubtleDivider,
    error = LiveCrimson,
    onError = TvTextPrimary,
)

private object ColorTokens {
    val MobileSubtleDivider = androidx.compose.ui.graphics.Color(0xFF221A36)
}

// Sharper geometric Cyberpunk silhouette
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp),
)

// Razor-crisp Cyberpunk geometry for Android TV Box
val TvShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

@Composable
fun AzCanliTheme(
    isTvEdition: Boolean = false,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalIsTvTheme provides isTvEdition) {
        MaterialTheme(
            colorScheme = if (isTvEdition) TvCinemaColorScheme else MobileEmeraldColorScheme,
            typography = AppTypography,
            shapes = if (isTvEdition) TvShapes else AppShapes,
            content = content,
        )
    }
}
