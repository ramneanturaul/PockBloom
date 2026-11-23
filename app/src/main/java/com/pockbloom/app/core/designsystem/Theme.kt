package com.pockbloom.app.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/**
 * Brand color roles. Lilac buttons carry Deep Plum text: white on lilac would fail
 * WCAG contrast, Deep Plum on lilac passes (about 5:1).
 */
private val PockColorScheme = lightColorScheme(
    primary = PockColors.BloomLilac,
    onPrimary = PockColors.DeepPlum,
    primaryContainer = PockColors.LilacSoft,
    onPrimaryContainer = PockColors.DeepPlum,
    secondary = PockColors.FreshMint,
    onSecondary = PockColors.DeepPlum,
    secondaryContainer = PockColors.MintSoft,
    onSecondaryContainer = PockColors.DeepPlum,
    tertiary = PockColors.Coral,
    onTertiary = PockColors.DeepPlum,
    tertiaryContainer = PockColors.CoralSoft,
    onTertiaryContainer = PockColors.DeepPlum,
    background = PockColors.WarmCream,
    onBackground = PockColors.DeepPlum,
    surface = PockColors.WarmCream,
    onSurface = PockColors.DeepPlum,
    surfaceVariant = PockColors.LilacSoft,
    onSurfaceVariant = PockColors.PlumMuted,
    surfaceContainerLowest = PockColors.White,
    surfaceContainerLow = PockColors.White,
    surfaceContainer = PockColors.White,
    surfaceContainerHigh = PockColors.White,
    surfaceContainerHighest = PockColors.LilacSoft,
    outline = PockColors.PlumMuted,
    outlineVariant = PockColors.Outline,
    error = PockColors.Coral,
    onError = PockColors.DeepPlum,
    errorContainer = PockColors.CoralSoft,
    onErrorContainer = PockColors.DeepPlum,
)

private val PockShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** V1 uses the light brand theme only (DECISIONS D5.9). */
@Composable
fun PockBloomTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PockColorScheme,
        typography = PockTypography,
        shapes = PockShapes,
        content = content,
    )
}
