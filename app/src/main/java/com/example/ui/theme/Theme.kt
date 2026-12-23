package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AtlasDarkColorScheme = darkColorScheme(
    primary = AntiqueGold,
    onPrimary = VoidObsidian,
    primaryContainer = DeepGold,
    onPrimaryContainer = IvoryParchment,
    secondary = CalmJade,
    onSecondary = VoidObsidian,
    secondaryContainer = AtlasSurfaceHigh,
    onSecondaryContainer = IvoryParchment,
    tertiary = EmberTerracotta,
    onTertiary = VoidObsidian,
    background = VoidObsidian,
    onBackground = IvoryParchment,
    surface = SlateAbyss,
    onSurface = IvoryParchment,
    surfaceVariant = AtlasSurface,
    onSurfaceVariant = MistInk,
    surfaceContainerLowest = VoidObsidian,
    surfaceContainerLow = SlateAbyss,
    surfaceContainer = AtlasSurface,
    surfaceContainerHigh = AtlasSurfaceRaised,
    surfaceContainerHighest = AtlasSurfaceHigh,
    outline = AtlasOutline,
    outlineVariant = AtlasOutline.copy(alpha = 0.55f),
    error = CrisisCrimson,
    onError = VoidObsidian
)

private val AtlasShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TheCreatorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AtlasDarkColorScheme,
        typography = CreatorTypography,
        shapes = AtlasShapes,
        content = content
    )
}
