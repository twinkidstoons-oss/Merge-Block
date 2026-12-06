package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BlockShotDarkColorScheme = darkColorScheme(
    primary = AccentCyan,
    onPrimary = BgObsidianTop,
    secondary = AccentIndigo,
    onSecondary = TextPrimary,
    tertiary = AccentGold,
    onTertiary = BgObsidianTop,
    background = BgObsidianTop,
    onBackground = TextPrimary,
    surface = SurfaceModal,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceHudPill,
    onSurfaceVariant = TextSecondary,
    error = AccentDanger,
    onError = TextPrimary
)

@Composable
fun BlockShotTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BlockShotDarkColorScheme,
        typography = BlockShotTypography,
        content = content
    )
}
