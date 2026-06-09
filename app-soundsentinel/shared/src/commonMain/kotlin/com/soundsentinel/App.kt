package com.soundsentinel

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.kmp.theme.NeobrutalismTheme
import com.soundsentinel.core.AudioClip
import com.soundsentinel.core.RecordingState
import com.soundsentinel.core.Settings
import com.soundsentinel.ui.DashboardScreen
import com.soundsentinel.ui.SettingsScreen
import com.soundsentinel.ui.SoundSentinelUiState

private val SOUNDSENTINEL_ACCENT = Color(0xFF00F5D4)

@Composable
fun App(
    uiState: SoundSentinelUiState = SoundSentinelUiState(),
    onStartService: () -> Unit = {},
    onStopService: () -> Unit = {},
    onRequestPermissions: () -> Unit = {},
    onToggleSettings: () -> Unit = {},
    onToggleDebug: () -> Unit = {},
    onUpdateSettings: (Settings) -> Unit = {},
    onPlayClip: (AudioClip) -> Unit = {},
    onTogglePlayback: () -> Unit = {},
    onSeekPlayback: (Long) -> Unit = {},
    onShareClip: (AudioClip) -> Unit = {},
    onMergeSession: (List<AudioClip>) -> Unit = {},
) {
    NeobrutalismTheme(accent = SOUNDSENTINEL_ACCENT) {
        Surface(modifier = Modifier.fillMaxSize()) {
            if (uiState.showSettings) {
                SettingsScreen(
                    settings = uiState.settings,
                    onUpdateSettings = onUpdateSettings,
                    onClose = onToggleSettings,
                )
            } else {
                DashboardScreen(
                    uiState = uiState,
                    onStartService = onStartService,
                    onStopService = onStopService,
                    onRequestPermissions = onRequestPermissions,
                    onToggleSettings = onToggleSettings,
                    onToggleDebug = onToggleDebug,
                    onUpdateSettings = onUpdateSettings,
                    onPlayClip = onPlayClip,
                    onTogglePlayback = onTogglePlayback,
                    onSeekPlayback = onSeekPlayback,
                    onShareClip = onShareClip,
                    onMergeSession = onMergeSession,
                )
            }
        }
    }
}
