package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val SonoraDarkColorScheme = darkColorScheme(
    primary = SonoraEmerald,
    onPrimary = SonoraObsidian,
    primaryContainer = SonoraEmeraldDeep,
    onPrimaryContainer = SonoraEmerald,
    secondary = SonoraIndigo,
    onSecondary = SonoraObsidian,
    secondaryContainer = SonoraIndigoDeep,
    onSecondaryContainer = SonoraTextPrimary,
    tertiary = SonoraAmber,
    onTertiary = SonoraObsidian,
    background = SonoraObsidian,
    onBackground = SonoraTextPrimary,
    surface = SonoraSurface,
    onSurface = SonoraTextPrimary,
    surfaceVariant = SonoraSurfaceElevated,
    onSurfaceVariant = SonoraTextSecondary,
    surfaceContainerLowest = SonoraObsidian,
    surfaceContainerLow = SonoraMidnight,
    surfaceContainer = SonoraSurface,
    surfaceContainerHigh = SonoraSurfaceElevated,
    surfaceContainerHighest = SonoraSurfaceHigh,
    outline = SonoraBorderSubtle,
    outlineVariant = SonoraSurfaceHigh,
    error = SonoraError,
    onError = SonoraObsidian
)

val SonoraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SonoraTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SonoraDarkColorScheme,
        typography = SonoraTypography,
        shapes = SonoraShapes,
        content = content
    )
}
