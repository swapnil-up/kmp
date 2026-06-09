package com.kmp.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object NeoDims {
    val border = 2.5.dp
    val radiusCard = 8.dp
    val radiusPill = 9999.dp
}

private val NeoShapes = Shapes(
    small = RoundedCornerShape(NeoDims.radiusCard),
    medium = RoundedCornerShape(NeoDims.radiusCard),
    large = RoundedCornerShape(NeoDims.radiusCard),
)

fun neoColorScheme(
    accent: Color,
    isDark: Boolean,
) = if (isDark) darkColorScheme(
    primary = accent,
    onPrimary = NeoColors.INK_DARK,
    primaryContainer = accent.copy(alpha = 0.2f),
    onPrimaryContainer = NeoColors.INK_DARK,
    secondary = accent,
    onSecondary = NeoColors.INK_DARK,
    surface = NeoColors.BG_DARK,
    onSurface = NeoColors.INK_DARK,
    surfaceVariant = NeoColors.BG_DARK,
    onSurfaceVariant = NeoColors.INK_DARK.copy(alpha = 0.85f),
    background = NeoColors.BG_DARK,
    onBackground = NeoColors.INK_DARK,
    outline = NeoColors.INK_DARK,
    outlineVariant = NeoColors.INK_DARK.copy(alpha = 0.3f),
    error = NeoColors.RED,
    onError = NeoColors.INK_DARK,
) else lightColorScheme(
    primary = accent,
    onPrimary = NeoColors.INK,
    primaryContainer = accent.copy(alpha = 0.15f),
    onPrimaryContainer = NeoColors.INK,
    secondary = NeoColors.INK,
    onSecondary = NeoColors.BG,
    surface = NeoColors.BG,
    onSurface = NeoColors.INK,
    surfaceVariant = NeoColors.BG,
    onSurfaceVariant = NeoColors.INK.copy(alpha = 0.85f),
    background = NeoColors.BG,
    onBackground = NeoColors.INK,
    outline = NeoColors.INK,
    outlineVariant = NeoColors.INK.copy(alpha = 0.3f),
    error = NeoColors.RED,
    onError = NeoColors.INK,
)

@Composable
fun NeobrutalismTheme(
    accent: Color,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = neoColorScheme(accent = accent, isDark = darkTheme),
        typography = NeoType,
        shapes = NeoShapes,
        content = content,
    )
}
