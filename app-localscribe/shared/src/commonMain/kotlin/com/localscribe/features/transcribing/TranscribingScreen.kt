package com.localscribe.features.transcribing

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kmp.theme.NeoButton
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TranscribingScreen(
    filePath: String,
    onComplete: (Long) -> Unit,
    onCancel: () -> Unit,
    onGoToSettings: (() -> Unit)? = null,
) {
    val viewModel = koinViewModel<TranscribingViewModel>()
    val state by viewModel.state.collectAsState()

    LaunchedEffect(filePath) {
        viewModel.start(filePath)
    }

    LaunchedEffect(state.status) {
        if (state.status == TranscribingStatus.Completed && state.resultId != null) {
            onComplete(state.resultId!!)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        when (state.status) {
            TranscribingStatus.Idle,
            TranscribingStatus.Completed -> { }

            TranscribingStatus.ModelMissing -> {
                AlertDialog(
                    onDismissRequest = onCancel,
                    title = { Text("No Model Found") },
                    text = {
                        Text("You need to download a model before transcribing. Download the Base model (148 MB)?")
                    },
                    confirmButton = {
                        NeoButton(onClick = { viewModel.downloadAndTranscribe() }) {
                            Text("Download")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { viewModel.skipDownload() }) {
                            Text("Cancel")
                        }
                    },
                )
            }

            TranscribingStatus.DownloadingModel -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(64.dp).alpha(pulseAlpha),
                        strokeWidth = 5.dp,
                    )

                    Spacer(Modifier.height(32.dp))

                    Text(
                        text = state.statusText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(16.dp))

                    LinearProgressIndicator(
                        progress = { state.modelDownloadProgress },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "${(state.modelDownloadProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(24.dp))

                    NeoButton(onClick = {
                        viewModel.cancelDownload()
                        onCancel()
                    }) {
                        Text("Cancel Download")
                    }
                }
            }

            TranscribingStatus.Transcribing -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(64.dp).alpha(pulseAlpha),
                        strokeWidth = 5.dp,
                    )

                    Spacer(Modifier.height(32.dp))

                    Text(
                        text = state.statusText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = formatElapsed(state.elapsedMs),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Spacer(Modifier.height(24.dp))

                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                    )

                    Spacer(Modifier.height(32.dp))

                    NeoButton(onClick = {
                        viewModel.cancel()
                        onCancel()
                    }) {
                        Text("Cancel")
                    }
                }
            }

            TranscribingStatus.Error -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                ) {
                    Text(
                        text = "Error",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = state.error ?: "Unknown error",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(24.dp))
                    if (onGoToSettings != null) {
                        NeoButton(onClick = onGoToSettings) {
                            Text("Go to Settings")
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    NeoButton(onClick = onCancel) {
                        Text("Back")
                    }
                }
            }
        }
    }
}

private fun formatElapsed(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = (totalSeconds / 60).toInt()
    val seconds = (totalSeconds % 60).toInt()
    return buildString {
        append(minutes.toString().padStart(2, '0'))
        append(":")
        append(seconds.toString().padStart(2, '0'))
    }
}
