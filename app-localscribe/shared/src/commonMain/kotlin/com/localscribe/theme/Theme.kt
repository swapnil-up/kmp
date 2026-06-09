package com.localscribe.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class ThemeMode {
    System,
    Light,
    Dark,
}

interface ThemeRepository {
    fun getMode(): ThemeMode
    fun setMode(mode: ThemeMode)
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF006B5E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF7CF8E5),
    onPrimaryContainer = Color(0xFF00201C),
    secondary = Color(0xFF4A6B8A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3E3FF),
    onSecondaryContainer = Color(0xFF031E34),
    tertiary = Color(0xFF9C4336),
    onTertiary = Color.White,
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surface = Color(0xFFF7FAF8),
    onSurface = Color(0xFF181D1B),
    surfaceVariant = Color(0xFFDBE5E1),
    onSurfaceVariant = Color(0xFF3F4945),
    outline = Color(0xFF6F7976),
    outlineVariant = Color(0xFFBFC9C5),
    background = Color(0xFFF7FAF8),
    onBackground = Color(0xFF181D1B),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5CDBC8),
    onPrimary = Color(0xFF003833),
    primaryContainer = Color(0xFF005048),
    onPrimaryContainer = Color(0xFF7CF8E5),
    secondary = Color(0xFFA4C9FE),
    onSecondary = Color(0xFF0A334B),
    secondaryContainer = Color(0xFF2B4A63),
    onSecondaryContainer = Color(0xFFD3E3FF),
    tertiary = Color(0xFFFFB4A7),
    onTertiary = Color(0xFF561E15),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surface = Color(0xFF181D1B),
    onSurface = Color(0xFFE0E4E1),
    surfaceVariant = Color(0xFF3F4945),
    onSurfaceVariant = Color(0xFFBFC9C5),
    outline = Color(0xFF899390),
    outlineVariant = Color(0xFF3F4945),
    background = Color(0xFF181D1B),
    onBackground = Color(0xFFE0E4E1),
)

@Composable
fun LocalScribeTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
        ThemeMode.System -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        content = content,
    )
}
