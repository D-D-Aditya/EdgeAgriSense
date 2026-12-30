package com.example.edgeagrisense.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val EdgeAgriLightColorScheme = lightColorScheme(
    primary = Forest,
    onPrimary = SurfaceWhite,
    primaryContainer = ForestTint,
    onPrimaryContainer = ForestDark,
    secondary = Leaf,
    onSecondary = SurfaceWhite,
    secondaryContainer = LeafTint,
    onSecondaryContainer = Forest,
    tertiary = Gold,
    onTertiary = SurfaceWhite,
    tertiaryContainer = GoldTint,
    onTertiaryContainer = GoldDark,
    background = CanvasBg,
    onBackground = Ink,
    surface = SurfaceWhite,
    onSurface = Ink,
    surfaceVariant = CanvasBg,
    onSurfaceVariant = InkMuted,
    outline = BorderSubtle,
    error = Danger,
    onError = SurfaceWhite,
    errorContainer = DangerTint,
    onErrorContainer = Danger
)

@Composable
fun EdgeAgriSenseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EdgeAgriLightColorScheme,
        typography = Typography,
        content = content
    )
}
