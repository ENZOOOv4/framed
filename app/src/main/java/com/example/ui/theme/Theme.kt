package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FramedColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = Obsidian,
    primaryContainer = AmberDeep,
    onPrimaryContainer = AmberGlow,
    secondary = WarmIvory,
    onSecondary = Obsidian,
    secondaryContainer = SlateSurface,
    onSecondaryContainer = WarmIvory,
    tertiary = HalationRed,
    onTertiary = WarmIvory,
    background = Obsidian,
    onBackground = WarmIvory,
    surface = Charcoal,
    onSurface = WarmIvory,
    surfaceVariant = Graphite,
    onSurfaceVariant = SilverMist,
    outline = Hairline,
    outlineVariant = SlateSurface,
    error = HalationRed,
    onError = WarmIvory
)

val FramedShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun FramedTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FramedColorScheme,
        typography = AppTypography,
        shapes = FramedShapes,
        content = content
    )
}
