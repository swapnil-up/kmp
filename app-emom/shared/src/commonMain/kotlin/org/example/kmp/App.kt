package org.example.kmp

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import org.example.kmp.timer.FlowTimerViewModel
import org.example.kmp.timer.TimerScreen

@Composable
fun App() {
    val viewModel = remember { FlowTimerViewModel().also { FlowTimerViewModel.currentViewModel = it } }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            TimerScreen(viewModel)
        }
    }
}
