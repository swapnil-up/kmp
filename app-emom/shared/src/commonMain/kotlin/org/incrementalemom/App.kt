package org.incrementalemom

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import org.incrementalemom.theme.AppTypography
import org.incrementalemom.timer.FlowTimerViewModel
import org.incrementalemom.timer.ThemeMode
import org.incrementalemom.timer.TimerScreen

private val StudioLight = lightColorScheme(
    primary = Color(0xFF1A1A1A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF0F0F0),
    onPrimaryContainer = Color(0xFF1A1A1A),
    secondary = Color(0xFF6B6B6B),
    onSecondary = Color.White,
    surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFF2F2F2),
    onSurfaceVariant = Color(0xFF6B6B6B),
    background = Color.White,
    onBackground = Color(0xFF1A1A1A),
    outline = Color(0xFFD4D4D4),
    outlineVariant = Color(0xFFE8E8E8),
)

private val StudioDark = darkColorScheme(
    primary = Color.White,
    onPrimary = Color(0xFF1A1A1A),
    primaryContainer = Color(0xFF2A2A2A),
    onPrimaryContainer = Color(0xFFE0E0E0),
    secondary = Color(0xFF9E9E9E),
    onSecondary = Color(0xFF1A1A1A),
    surface = Color(0xFF1A1A1A),
    onSurface = Color(0xFFE0E0E0),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFF9E9E9E),
    background = Color(0xFF121212),
    onBackground = Color(0xFFE0E0E0),
    outline = Color(0xFF3A3A3A),
    outlineVariant = Color(0xFF2A2A2A),
)

@Composable
fun App() {
    val viewModel = viewModel<FlowTimerViewModel>()
    val systemDark = isSystemInDarkTheme()

    val colorScheme = when (viewModel.themeMode) {
        ThemeMode.System -> if (systemDark) StudioDark else StudioLight
        ThemeMode.Light -> StudioLight
        ThemeMode.Dark -> StudioDark
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography
    ) {
        Surface(modifier = Modifier.fillMaxSize()) {
            TimerScreen(viewModel)
        }
    }
}
