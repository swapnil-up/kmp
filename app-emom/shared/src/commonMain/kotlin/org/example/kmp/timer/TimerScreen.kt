package org.example.kmp.timer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.example.kmp.triggerHaptic

@Composable
fun TimerScreen(viewModel: FlowTimerViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showExitDialog by remember { mutableStateOf(false) }

    DisposableEffect(state) {
        BackPressHandler.onBackPressed = if (state is TimerState.Idle) {
            null
        } else {
            { showExitDialog = true }
        }
        onDispose { BackPressHandler.onBackPressed = null }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Exit workout?") },
            text = { Text("Your progress will be lost.") },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    viewModel.reset()
                }) { Text("Exit") }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) { Text("Cancel") }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize().safeContentPadding()) {
        if (state !is TimerState.Idle) {
            IconButton(
                onClick = {
                    triggerHaptic()
                    showExitDialog = true
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .semantics { contentDescription = "Back" }
            ) {
                BackArrowIcon()
            }
        }

        AnimatedContent(
            targetState = state,
            transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
            label = "timer",
            modifier = Modifier.fillMaxSize()
        ) { current ->
            when (current) {
                is TimerState.Idle -> IdleContent(viewModel)
                is TimerState.Starting -> StartingContent(current.count)
                is TimerState.Running -> RunningContent(current)
                is TimerState.Finished -> FinishedContent(current)
            }
        }

        if (state is TimerState.Running) {
            val running = state as TimerState.Running
            AddRoundButton(
                onClick = {
                    triggerHaptic()
                    viewModel.addExtraRound()
                },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp)
            )
        }
    }
}

@Composable
private fun BackArrowIcon() {
    Canvas(modifier = Modifier.size(28.dp)) {
        val stroke = 2.5f * density
        val gap = 7f * density
        val h = size.height
        val cx = size.width / 2f

        drawLine(
            color = Color.Gray,
            start = androidx.compose.ui.geometry.Offset(cx, gap),
            end = androidx.compose.ui.geometry.Offset(gap, h / 2f),
            strokeWidth = stroke,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
        drawLine(
            color = Color.Gray,
            start = androidx.compose.ui.geometry.Offset(gap, h / 2f),
            end = androidx.compose.ui.geometry.Offset(cx, h - gap),
            strokeWidth = stroke,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    }
}

// ── Idle ──────────────────────────────────────────────────────────────────

@Composable
private fun IdleContent(viewModel: FlowTimerViewModel) {
    var minutes by remember { mutableStateOf(viewModel.durationMinutes.toString()) }
    val onSurface = MaterialTheme.colorScheme.onSurface

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "EMOM",
            fontSize = 13.sp,
            letterSpacing = 4.sp,
            fontWeight = FontWeight.Medium,
            color = onSurface.copy(alpha = 0.35f)
        )

        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = minutes,
            onValueChange = { input ->
                val filtered = input.filter { it.isDigit() }.take(2)
                minutes = filtered
                val n = filtered.toIntOrNull()
                if (n != null && n in 1..99) viewModel.setDuration(n)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = LocalTextStyle.current.copy(
                fontSize = 56.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = onSurface
            ),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = onSurface.copy(alpha = 0.12f),
                focusedBorderColor = onSurface.copy(alpha = 0.3f),
                cursorColor = onSurface.copy(alpha = 0.5f)
            ),
            modifier = Modifier.width(180.dp)
        )

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                triggerHaptic()
                val n = minutes.toIntOrNull()
                if (n != null && n in 1..99) viewModel.setDuration(n)
                viewModel.start()
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = onSurface,
                contentColor = MaterialTheme.colorScheme.background
            ),
            modifier = Modifier.height(52.dp).width(180.dp)
        ) {
            Text("START", fontSize = 15.sp, fontWeight = FontWeight(600), letterSpacing = 1.sp)
        }

        Spacer(Modifier.weight(1f))

        ThemeSelector(
            current = viewModel.themeMode,
            onSelect = {
                triggerHaptic()
                viewModel.toggleTheme()
            },
            modifier = Modifier.padding(bottom = 16.dp)
        )
    }
}

@Composable
private fun ThemeSelector(current: ThemeMode, onSelect: () -> Unit, modifier: Modifier = Modifier) {
    val onSurface = MaterialTheme.colorScheme.onSurface

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ThemeMode.entries.forEach { mode ->
            val isActive = mode == current
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isActive) onSurface.copy(alpha = 0.6f) else onSurface.copy(alpha = 0.15f))
                    .clickable { onSelect() }
            )
        }
    }
}

// ── Starting ──────────────────────────────────────────────────────────────

@Composable
private fun StartingContent(count: Int) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = count.toString(),
            fontSize = 160.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

// ── Running ───────────────────────────────────────────────────────────────

@Composable
private fun RunningContent(state: TimerState.Running) {
    val isAlert = state.alertStep != null
    val displaySize = if (isAlert) 128.sp else 96.sp
    val onBg = MaterialTheme.colorScheme.onBackground

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.weight(1f))

        Text(
            text = state.displayText,
            fontSize = displaySize,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = if (state.alertStep == 0) MaterialTheme.colorScheme.primary else onBg,
            lineHeight = displaySize
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "${state.currentRound} / ${state.totalRounds}",
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = onBg.copy(alpha = 0.4f)
        )

        Spacer(Modifier.weight(1f))
    }
}

// ── Add Round ─────────────────────────────────────────────────────────────

@Composable
private fun AddRoundButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val onSurface = MaterialTheme.colorScheme.onSurface

    TextButton(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            "+ add minute",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = onSurface.copy(alpha = 0.45f)
        )
    }
}

// ── Finished ──────────────────────────────────────────────────────────────

@Composable
private fun FinishedContent(state: TimerState.Finished) {
    val onBg = MaterialTheme.colorScheme.onBackground

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "DONE",
            fontSize = 14.sp,
            letterSpacing = 4.sp,
            fontWeight = FontWeight.Medium,
            color = onBg.copy(alpha = 0.35f)
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = state.message,
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = onBg
        )
    }
}
