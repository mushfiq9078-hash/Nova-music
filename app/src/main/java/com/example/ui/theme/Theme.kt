package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NovaLightColorScheme = lightColorScheme(
    primary = NovaRedPrimary,
    onPrimary = Color.White,
    primaryContainer = NovaRedSoftContainer,
    onPrimaryContainer = NovaRedDeep,
    secondary = NovaRedBright,
    onSecondary = Color.White,
    secondaryContainer = NovaCanvasBlush,
    onSecondaryContainer = NovaRedDeep,
    tertiary = NovaRedDeep,
    onTertiary = Color.White,
    background = NovaWhite,
    onBackground = NovaInkPrimary,
    surface = NovaWhite,
    onSurface = NovaInkPrimary,
    surfaceVariant = NovaSurfaceSubtle,
    onSurfaceVariant = NovaInkSecondary,
    surfaceContainerLowest = NovaWhite,
    surfaceContainerLow = NovaCanvasWarm,
    surfaceContainer = NovaSurfaceSubtle,
    surfaceContainerHigh = NovaCanvasBlush,
    surfaceContainerHighest = NovaRedSoftContainer,
    outline = NovaSurfaceOutline,
    outlineVariant = NovaCanvasBlush,
    error = NovaRedDeep,
    onError = Color.White,
    errorContainer = NovaRedSoftContainer,
    onErrorContainer = NovaRedDeep,
)

private val NovaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun NovaMusicTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = NovaLightColorScheme,
        typography = NovaTypography,
        shapes = NovaShapes,
        content = content,
    )
}
