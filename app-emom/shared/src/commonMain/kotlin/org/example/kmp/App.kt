package org.example.kmp

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import org.example.kmp.timer.FlowTimerViewModel
import org.example.kmp.timer.ThemeMode
import org.example.kmp.timer.TimerScreen

@Composable
fun App() {
    val viewModel = remember { FlowTimerViewModel().also { FlowTimerViewModel.currentViewModel = it } }
    val systemDark = isSystemInDarkTheme()

    val colorScheme = when (viewModel.themeMode) {
        ThemeMode.System -> if (systemDark) darkColorScheme() else lightColorScheme()
        ThemeMode.Light -> lightColorScheme()
        ThemeMode.Dark -> darkColorScheme()
    }

    MaterialTheme(colorScheme = colorScheme) {
        Surface(modifier = Modifier.fillMaxSize()) {
            TimerScreen(viewModel)
        }
    }
}
