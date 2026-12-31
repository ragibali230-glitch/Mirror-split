package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MirrorSplitColorScheme = darkColorScheme(
    primary = MirrorCyan,
    onPrimary = DeepNavy,
    primaryContainer = ElevatedSlate,
    onPrimaryContainer = IceWhite,
    secondary = MirrorMagenta,
    onSecondary = IceWhite,
    secondaryContainer = MidnightSlate,
    onSecondaryContainer = IceWhite,
    tertiary = MirrorGold,
    onTertiary = DeepNavy,
    background = DeepNavy,
    onBackground = IceWhite,
    surface = MidnightSlate,
    onSurface = IceWhite,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = MutedSlate,
    outline = SoftBorder,
    error = MirrorCoral,
    onError = DeepNavy
)

val MirrorSplitShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MirrorSplitTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MirrorSplitColorScheme,
        typography = MirrorSplitTypography,
        shapes = MirrorSplitShapes,
        content = content
    )
}
