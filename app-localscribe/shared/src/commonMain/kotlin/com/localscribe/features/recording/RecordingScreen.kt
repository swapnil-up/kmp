package com.localscribe.features.recording

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localscribe.permissions.RequestRecordAudioPermission
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun RecordingScreen(
    onRecordingComplete: (String) -> Unit,
    onBack: () -> Unit,
) {
    val viewModel = koinViewModel<RecordingViewModel>()
    val state by viewModel.state.collectAsState()

    var permissionTrigger by remember { mutableStateOf(false) }

    RequestRecordAudioPermission(
        trigger = permissionTrigger,
        onGranted = { viewModel.start() },
        onDenied = { permissionTrigger = false },
    )

    LaunchedEffect(state.status) {
        if (state.status == RecordingStatus.Stopped && state.filePath != null) {
            onRecordingComplete(state.filePath!!)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))

        TimerDisplay(elapsedMs = state.elapsedTimeMs)

        Spacer(Modifier.height(48.dp))

        val statusText = when (state.status) {
            RecordingStatus.Idle -> "Tap to record"
            RecordingStatus.Recording -> "Recording\u2026"
            RecordingStatus.Paused -> "Paused"
            RecordingStatus.Stopped -> ""
        }
        if (statusText.isNotEmpty()) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(32.dp))

        when (state.status) {
            RecordingStatus.Idle -> {
                Button(
                    onClick = { permissionTrigger = true },
                    modifier = Modifier.size(80.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Text("●", fontSize = 32.sp, color = MaterialTheme.colorScheme.onPrimary)
                }
            }
            RecordingStatus.Recording -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledIconButton(
                        onClick = { viewModel.pause() },
                        modifier = Modifier.size(56.dp),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                        ),
                    ) {
                        Text("❚❚", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { viewModel.stop() },
                        modifier = Modifier.size(64.dp),
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Box(
                            modifier = Modifier.size(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                modifier = Modifier.size(20.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.onError,
                            ) {}
                        }
                    }
                }
            }
            RecordingStatus.Paused -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledIconButton(
                        onClick = { viewModel.resume() },
                        modifier = Modifier.size(56.dp),
                        shape = CircleShape,
                    ) {
                        Text("▶", fontSize = 20.sp)
                    }
                    Button(
                        onClick = { viewModel.stop() },
                        modifier = Modifier.size(64.dp),
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Box(
                            modifier = Modifier.size(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                modifier = Modifier.size(20.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.onError,
                            ) {}
                        }
                    }
                }
            }
            RecordingStatus.Stopped -> { }
        }

        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun TimerDisplay(elapsedMs: Long) {
    val totalSeconds = elapsedMs / 1000
    val minutes = (totalSeconds / 60).toInt()
    val seconds = (totalSeconds % 60).toInt()
    val millis = ((elapsedMs % 1000) / 100).toInt()

    val text = buildString {
        append(minutes.toString().padStart(2, '0'))
        append(":")
        append(seconds.toString().padStart(2, '0'))
        append(".")
        append(millis)
    }

    Text(
        text = text,
        style = MaterialTheme.typography.displayLarge.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
        ),
        color = MaterialTheme.colorScheme.onSurface,
    )
}
