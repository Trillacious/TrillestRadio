package com.trillai.trillestradio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val TacticalDarkColorScheme = darkColorScheme(
    primary = RadarCyan,
    onPrimary = TextInverse,
    primaryContainer = RadarCyanContainer,
    onPrimaryContainer = RadarCyan,
    secondary = SignalAmber,
    onSecondary = TextInverse,
    secondaryContainer = SignalAmberContainer,
    onSecondaryContainer = SignalAmber,
    tertiary = SignalEmerald,
    onTertiary = TextInverse,
    tertiaryContainer = SignalEmeraldContainer,
    onTertiaryContainer = SignalEmerald,
    error = DispatchCrimson,
    onError = TextPrimary,
    errorContainer = DispatchCrimsonContainer,
    onErrorContainer = DispatchCrimson,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceDeck,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SurfaceDeck,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceHighlight,
    surfaceContainerHighest = BorderHairline,
    outline = BorderHairline,
    outlineVariant = BorderSubtle,
)

@Composable
fun TrillestRadioTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = TacticalDarkColorScheme,
        typography = ScannerTypography,
        shapes = ScannerShapes,
        content = content,
    )
}
