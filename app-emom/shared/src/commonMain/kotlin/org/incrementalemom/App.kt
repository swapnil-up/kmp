package org.incrementalemom

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kmp.theme.NeobrutalismTheme
import org.incrementalemom.timer.FlowTimerViewModel
import org.incrementalemom.timer.ThemeMode
import org.incrementalemom.timer.TimerScreen

private val EMOM_ACCENT = Color(0xFFFFD60A)

@Composable
fun App() {
    val viewModel = viewModel<FlowTimerViewModel>()

    NeobrutalismTheme(
        accent = EMOM_ACCENT,
        darkTheme = when (viewModel.themeMode) {
            ThemeMode.Dark -> true
            ThemeMode.Light -> false
            ThemeMode.System -> isSystemInDarkTheme()
        }
    ) {
        Surface(modifier = Modifier.fillMaxSize()) {
            TimerScreen(viewModel)
        }
    }
}
