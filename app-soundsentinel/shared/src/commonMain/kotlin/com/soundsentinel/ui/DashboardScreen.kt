package com.soundsentinel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soundsentinel.core.AudioClip
import com.soundsentinel.core.RecordingState
import com.soundsentinel.core.Settings

@Composable
fun DashboardScreen(
    uiState: SoundSentinelUiState,
    onStartService: () -> Unit,
    onStopService: () -> Unit,
    onRequestPermissions: () -> Unit,
    onToggleSettings: () -> Unit,
    onToggleDebug: () -> Unit,
    onUpdateSettings: (Settings) -> Unit,
    onPlayClip: (AudioClip) -> Unit,
    onTogglePlayback: () -> Unit,
    onSeekPlayback: (Long) -> Unit,
    onShareClip: (AudioClip) -> Unit,
    onMergeSession: (List<AudioClip>) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Sound Sentinel",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
            Row {
                IconButton(onClick = onToggleDebug) {
                    Text(
                        text = "\u2139",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                IconButton(onClick = onToggleSettings) {
                    Text(
                        text = "\u2699",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }
        }

        Spacer(Modifier.height(32.dp))

        StatusCard(state = uiState.currentState)

        Spacer(Modifier.height(16.dp))

        SignalMeter(
            level = uiState.signalLevel,
            rawLevel = uiState.rawLevel,
            triggerThreshold = uiState.triggerThreshold,
            releaseThreshold = uiState.releaseThreshold,
        )

        if (uiState.showDebug) {
            Spacer(Modifier.height(16.dp))
            DebugOverlay(
                rawLevel = uiState.rawLevel,
                smoothedLevel = uiState.signalLevel,
                triggerThreshold = uiState.triggerThreshold,
                releaseThreshold = uiState.releaseThreshold,
                isTriggered = uiState.isTriggered,
            )
        }

        Spacer(Modifier.height(24.dp))

        val permissionsGranted = uiState.hasAudioPermission && uiState.hasNotificationPermission

        if (!permissionsGranted) {
            Button(
                onClick = onRequestPermissions,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text("Grant Permissions", fontSize = 16.sp)
            }
            Spacer(Modifier.height(12.dp))
        }

        if (uiState.isServiceRunning) {
            Button(
                onClick = onStopService,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                ),
            ) {
                Text("Stop Service", fontSize = 16.sp)
            }
        } else {
            Button(
                onClick = onStartService,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                enabled = permissionsGranted,
            ) {
                Text("Start Service", fontSize = 16.sp)
            }
        }

        Spacer(Modifier.height(24.dp))

        RecordingsSection(
            sessions = uiState.sessions,
            clips = uiState.clips,
            playingClipId = uiState.playingClipId,
            isPlaying = uiState.isPlaying,
            playbackPosition = uiState.playbackPosition,
            playbackDuration = uiState.playbackDuration,
            onPlayClip = onPlayClip,
            onTogglePlayback = onTogglePlayback,
            onSeekPlayback = onSeekPlayback,
            onShareClip = onShareClip,
            onMergeSession = onMergeSession,
        )

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun StatusCard(state: RecordingState) {
    val (color, label, description) = when (state) {
        is RecordingState.Off -> Triple(Color.Gray, "Idle", "Service not running")
        is RecordingState.Monitoring -> Triple(Color(0xFF2196F3), "Monitoring", "Listening for trigger sounds...")
        is RecordingState.Recording -> Triple(Color(0xFFF44336), "Recording", "Capturing audio...")
        is RecordingState.Trailing -> Triple(Color(0xFFFF9800), "Trailing", "Waiting for silence...")
        is RecordingState.Finalizing -> Triple(Color(0xFF4CAF50), "Finalizing", "Saving recording...")
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(16.dp).clip(CircleShape).background(color),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
