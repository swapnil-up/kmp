package org.example.kmp.timer

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.example.kmp.DeviceBackHandler
import org.example.kmp.triggerHaptic

@Composable
fun TimerScreen(viewModel: FlowTimerViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showExitDialog by remember { mutableStateOf(false) }

    DisposableEffect(state) {
        DeviceBackHandler.onBackPressed = if (state is TimerState.Idle) {
            null
        } else {
            { showExitDialog = true }
        }
        onDispose { DeviceBackHandler.onBackPressed = null }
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
            TextButton(
                onClick = {
                    triggerHaptic()
                    showExitDialog = true
                },
                modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
            ) {
                Text("\u2190", fontSize = 24.sp)
            }
        }

        AnimatedContent(
            targetState = state,
            label = "timer",
            modifier = Modifier.fillMaxSize()
        ) { current ->
            when (current) {
                is TimerState.Idle -> IdleContent(viewModel)
                is TimerState.Starting -> StartingContent(current.count)
                is TimerState.Running -> RunningContent(viewModel, current)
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
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp)
            )
        }
    }
}

@Composable
private fun IdleContent(viewModel: FlowTimerViewModel) {
    var minutes by remember { mutableStateOf(viewModel.durationMinutes.toString()) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "EMOM",
            fontSize = 14.sp,
            letterSpacing = 4.sp,
            fontWeight = FontWeight.Medium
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
            label = { Text("Minutes") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = LocalTextStyle.current.copy(
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            ),
            modifier = Modifier.width(200.dp)
        )

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {
                triggerHaptic()
                val n = minutes.toIntOrNull()
                if (n != null && n in 1..99) viewModel.setDuration(n)
                viewModel.start()
            },
            modifier = Modifier.height(56.dp).width(200.dp)
        ) {
            Text("START", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.weight(1f))

        TextButton(
            onClick = {
                triggerHaptic()
                viewModel.toggleTheme()
            },
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            Text(
                text = viewModel.themeMode.name,
                fontSize = 12.sp
            )
        }
    }
}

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
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun RunningContent(viewModel: FlowTimerViewModel, state: TimerState.Running) {
    val displayText = if (state.alertStep != null) {
        when (state.alertStep) {
            0 -> "GO!"
            1 -> "1"
            2 -> "2"
            3 -> "3"
            else -> ""
        }
    } else {
        val mins = state.totalSecondsRemaining / 60
        val secs = state.totalSecondsRemaining % 60
        "${mins}:${"%02d".format(secs)}"
    }

    val fontSize = if (state.alertStep != null) 120.sp else 96.sp

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (state.alertStep == 0) "GO!" else "EMOM",
            fontSize = 14.sp,
            letterSpacing = 4.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = displayText,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = fontSize
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = "${state.currentRound} / ${state.totalRounds}",
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun AddRoundButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier) {
        Text("+ add minute", fontSize = 14.sp)
    }
}

@Composable
private fun FinishedContent(state: TimerState.Finished) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "DONE",
            fontSize = 14.sp,
            letterSpacing = 4.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(Modifier.height(16.dp))

        Text(
            text = state.message,
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}
