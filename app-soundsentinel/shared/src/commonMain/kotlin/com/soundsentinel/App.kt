package com.soundsentinel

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.soundsentinel.core.ClipStatus
import com.soundsentinel.core.RecordingState
import com.soundsentinel.core.Session

data class SoundSentinelUiState(
    val currentState: RecordingState = RecordingState.Off,
    val hasAudioPermission: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val sessions: List<Session> = emptyList(),
    val clips: List<AudioClip> = emptyList(),
) {
    val isServiceRunning: Boolean get() = currentState !is RecordingState.Off
}

@Composable
fun App(
    uiState: SoundSentinelUiState = SoundSentinelUiState(),
    onStartService: () -> Unit = {},
    onStopService: () -> Unit = {},
    onRequestPermissions: () -> Unit = {},
) {
    MaterialTheme(
        colorScheme = if (uiState.currentState is RecordingState.Off) {
            MaterialTheme.colorScheme
        } else {
            MaterialTheme.colorScheme
        }
    ) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(48.dp))

                Text(
                    text = "Sound Sentinel",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )

                Spacer(Modifier.height(32.dp))

                StatusCard(state = uiState.currentState)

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

                RecordingsSection(sessions = uiState.sessions, clips = uiState.clips)

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun RecordingsSection(sessions: List<Session>, clips: List<AudioClip>) {
    val sessionClips = sessions.associateBy({ it.id }, { session ->
        clips.filter { it.sessionId == session.id }
    })

    Text(
        text = "Recordings",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(12.dp))

    if (sessions.isEmpty()) {
        Text(
            text = "No recordings yet",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    sessions.forEach { session ->
        val sessionClipList = sessionClips[session.id] ?: emptyList()
        SessionCard(session = session, clips = sessionClipList)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SessionCard(session: Session, clips: List<AudioClip>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = session.status.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${clips.size} clip(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = session.startTime.toString().take(19),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (clips.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                clips.forEach { clip ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = clip.id.toString().take(8),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (clip.status == ClipStatus.COMPLETED) Color(0xFF4CAF50) else Color(0xFFFF9800),
                        )
                        Text(
                            text = "${clip.durationMs / 1000.0}s",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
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
