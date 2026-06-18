package com.stridezen.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stridezen.presentation.SessionPhase
import com.stridezen.presentation.TrackedRunUiState

@Composable
fun ActiveRunScreen(
    uiState: TrackedRunUiState,
    onPauseToggle: () -> Unit,
    onStop: () -> Unit,
    showDebugOverlay: Boolean = false
) {
    val targetColor = remember(uiState.currentSpm, uiState.targetSpm) {
        val deficit = uiState.targetSpm - uiState.currentSpm
        when {
            deficit <= 0 -> Color(0xFF1E2E2B)
            deficit < 10 -> Color(0xFF3A3421)
            else -> Color(0xFF422020)
        }
    }

    val animatedBackgroundColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 600)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(animatedBackgroundColor)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxHeight()
        ) {
            Text(
                text = formatElapsedTime(uiState.elapsedSeconds),
                fontSize = 28.sp,
                color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.padding(top = 40.dp)
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (uiState.currentSpm == 0) "--" else uiState.currentSpm.toString(),
                    fontSize = 120.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "TARGET ${uiState.targetSpm}",
                    fontSize = 16.sp,
                    letterSpacing = 2.sp,
                    color = Color.White.copy(alpha = 0.5f)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 40.dp)
            ) {
                Box(
                    modifier = Modifier
                        .padding(vertical = 12.dp)
                        .clickable { onPauseToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (uiState.currentPhase == SessionPhase.PAUSED) "RESUME" else "PAUSE",
                        fontSize = 20.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (uiState.currentPhase == SessionPhase.PAUSED) {
                    Box(
                        modifier = Modifier
                            .padding(vertical = 12.dp)
                            .clickable { onStop() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "STOP",
                            fontSize = 20.sp,
                            color = Color.White.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (showDebugOverlay) {
            DebugOverlay(uiState, Modifier.align(Alignment.TopEnd))
        }
    }
}

@Composable
private fun DebugOverlay(uiState: TrackedRunUiState, modifier: Modifier = Modifier) {
    val magnified = (uiState.currentMagnitude / 40f).coerceIn(0f, 1f)
    Column(
        modifier = modifier.padding(12.dp)
    ) {
        Text(
            text = "samples: ${uiState.sampleCount}",
            fontSize = 10.sp,
            color = Color.White.copy(alpha = 0.5f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 2.dp)
        ) {
            Text(
                text = "mag",
                fontSize = 10.sp,
                color = Color.White.copy(alpha = 0.5f)
            )
            Box(
                modifier = Modifier
                    .padding(start = 4.dp)
                    .fillMaxWidth(0.5f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.15f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(magnified)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.6f))
                )
            }
        }
    }
}

internal fun formatElapsedTime(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "${pad(mins)}:${pad(secs)}"
}

private fun pad(n: Long): String {
    val s = n.toString()
    return if (s.length >= 2) s else "0$s"
}
