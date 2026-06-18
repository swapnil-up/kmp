package com.stridezen.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.stridezen.presentation.SessionPhase
import com.stridezen.presentation.TrackedRunUiState

@Composable
fun StrideZenApp(
    uiState: TrackedRunUiState,
    onStartTriggered: (Int) -> Unit,
    onPauseToggleRequested: () -> Unit,
    onStopRequested: () -> Unit,
    onExportGpxRequested: () -> Unit,
    onDiscardRequested: () -> Unit,
    showDebugOverlay: Boolean = false
) {
    MaterialTheme {
        when (uiState.currentPhase) {
            SessionPhase.IDLE -> {
                SetupScreen(onStart = onStartTriggered)
            }

            SessionPhase.TRACKING, SessionPhase.PAUSED -> {
                ActiveRunScreen(
                    uiState = uiState,
                    onPauseToggle = onPauseToggleRequested,
                    onStop = onStopRequested,
                    showDebugOverlay = showDebugOverlay
                )
            }

            SessionPhase.SUMMARY -> {
                SummaryScreen(
                    uiState = uiState,
                    onShareGpx = onExportGpxRequested,
                    onDiscard = onDiscardRequested
                )
            }
        }
    }
}
