package com.stridezen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.stridezen.presentation.SessionPhase
import com.stridezen.presentation.TrackedRunUiState
import com.stridezen.ui.StrideZenApp

@Composable
fun App() {
    var uiState by remember { mutableStateOf(TrackedRunUiState()) }

    StrideZenApp(
        uiState = uiState,
        onStartTriggered = { targetSpm ->
            uiState = uiState.copy(
                targetSpm = targetSpm,
                currentPhase = SessionPhase.TRACKING
            )
        },
        onPauseToggleRequested = {
            uiState = uiState.copy(
                currentPhase = if (uiState.currentPhase == SessionPhase.PAUSED)
                    SessionPhase.TRACKING else SessionPhase.PAUSED
            )
        },
        onStopRequested = {
            uiState = uiState.copy(currentPhase = SessionPhase.SUMMARY)
        },
        onExportGpxRequested = {
            /* no-op — standalone preview */
        },
        onDiscardRequested = {
            uiState = TrackedRunUiState()
        }
    )
}
