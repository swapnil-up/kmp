package org.example.kmp.timer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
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

@Composable
fun TimerScreen(viewModel: FlowTimerViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showExitDialog by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    DisposableEffect(state) {
        FlowTimerViewModel.backPressHandler.callback = when (state) {
            is TimerState.Idle -> null
            is TimerState.Finished -> { { viewModel.reset() } }
            else -> { { showExitDialog = true } }
        }
        onDispose { FlowTimerViewModel.backPressHandler.callback = null }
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

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = {
                Text(
                    "Settings",
                    fontWeight = FontWeight(600),
                    fontSize = 16.sp
                )
            },
            text = {
                SettingsContent(
                    viewModel = viewModel,
                    onDismiss = { showSettings = false }
                )
            },
            confirmButton = {}
        )
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = { Text("What is EMOM?") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("EMOM stands for \"Every Minute on the Minute\". At the start of each minute, you perform a set of exercises. Any time left in that minute is your rest period.", fontSize = 14.sp)
                    Text("How the timer works:", fontWeight = FontWeight(600), fontSize = 14.sp)
                    Text("- Minutes — total workout duration", fontSize = 14.sp)
                    Text("- Count-in — seconds before the first round starts. Audio plays on the last 3 ticks.", fontSize = 14.sp)
                    Text("- Warnings — optional alerts within each round at 5s, 10s, 15s, 30s", fontSize = 14.sp)
                    Text("- Round counter — shows current round / total rounds", fontSize = 14.sp)
                    Text("- + add minute — extends the workout by one extra round while running", fontSize = 14.sp)
                    Text("- back arrow / system back — exits the workout with confirmation", fontSize = 14.sp)
                    Text("- Settings (...) — configure count-in, warnings, sound, haptic, theme, and view history", fontSize = 14.sp)
                    Text("- Long workouts: set up to 99 minutes total duration", fontSize = 14.sp)
                    Text("- Count-in can be as short as 3 seconds or as long as 60 seconds", fontSize = 14.sp)
                    Text("- Multiple warnings can be active at the same time", fontSize = 14.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showHelp = false }) { Text("Close", fontWeight = FontWeight(600)) }
                    }
                }
            },
            confirmButton = {}
        )
    }

    Box(modifier = Modifier.fillMaxSize().safeContentPadding()) {
        if (state !is TimerState.Idle) {
            IconButton(
                onClick = {
                    if (state is TimerState.Finished) {
                        showExitDialog = false
                        viewModel.reset()
                    } else {
                        showExitDialog = true
                    }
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
                onClick = { viewModel.addExtraRound() },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp)
            )
        }

        if (state is TimerState.Idle) {
            IconButton(
                onClick = { showSettings = true },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 8.dp, start = 8.dp)
            ) {
                Text(
                    "...",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.25f)
                )
            }
            IconButton(
                onClick = { showHelp = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 8.dp, end = 8.dp)
            ) {
                Text(
                    "?",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.25f)
                )
            }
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
        Spacer(Modifier.weight(1f))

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

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {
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
    }
}

@Composable
private fun ThemeLabels(current: ThemeMode, onSelect: (ThemeMode) -> Unit, modifier: Modifier = Modifier) {
    val onSurface = MaterialTheme.colorScheme.onSurface

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ThemeMode.entries.forEach { mode ->
            val isActive = mode == current
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (isActive) onSurface.copy(alpha = 0.1f)
                        else Color.Transparent
                    )
                    .clickable { onSelect(mode) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = mode.name,
                    fontSize = 11.sp,
                    fontWeight = if (isActive) FontWeight(600) else FontWeight.Normal,
                    color = if (isActive) onSurface else onSurface.copy(alpha = 0.35f)
                )
            }
        }
    }
}

// ── Settings (in dialog) ──────────────────────────────────────────────────

@Composable
private fun SettingsContent(viewModel: FlowTimerViewModel, onDismiss: () -> Unit) {
    var countInText by remember { mutableStateOf(viewModel.countInSeconds.toString()) }
    val onSurface = MaterialTheme.colorScheme.onSurface

    LaunchedEffect(Unit) { viewModel.loadSessions() }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Count-in
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Count-in",
                fontSize = 12.sp,
                color = onSurface.copy(alpha = 0.35f),
                fontWeight = FontWeight.Medium
            )
            OutlinedTextField(
                value = countInText,
                onValueChange = { input ->
                    val filtered = input.filter { it.isDigit() }.take(2)
                    val n = filtered.toIntOrNull()
                    val effective = n?.coerceIn(3, 60) ?: 3
                    countInText = if (filtered.isEmpty()) "3" else filtered
                    viewModel.setCountIn(effective)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = onSurface
                ),
                suffix = { Text("s", fontSize = 12.sp, color = onSurface.copy(alpha = 0.3f)) },
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = onSurface.copy(alpha = 0.12f),
                    focusedBorderColor = onSurface.copy(alpha = 0.3f),
                    cursorColor = onSurface.copy(alpha = 0.5f)
                ),
                modifier = Modifier.width(100.dp)
            )
        }

        // Warnings
        Text(
            text = "Warnings",
            fontSize = 12.sp,
            color = onSurface.copy(alpha = 0.35f),
            fontWeight = FontWeight.Medium
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val warnValues = listOf(5, 10, 15, 30)
            warnValues.forEach { seconds ->
                val isActive = seconds in viewModel.activeWarnings
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isActive) onSurface else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isActive) onSurface else onSurface.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { viewModel.toggleWarning(seconds) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${seconds}s",
                        fontSize = 12.sp,
                        fontWeight = if (isActive) FontWeight(600) else FontWeight.Normal,
                        color = if (isActive) MaterialTheme.colorScheme.background else onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        }

        // Sound / Haptic / Theme
        Text(
            text = if (viewModel.soundEnabled) "Sound" else "Sound off",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (viewModel.soundEnabled) onSurface.copy(alpha = 0.5f) else onSurface.copy(alpha = 0.2f),
            modifier = Modifier.clickable { viewModel.toggleSound() }
        )
        Text(
            text = if (viewModel.hapticEnabled) "Haptic" else "Haptic off",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (viewModel.hapticEnabled) onSurface.copy(alpha = 0.5f) else onSurface.copy(alpha = 0.2f),
            modifier = Modifier.clickable { viewModel.toggleHaptic() }
        )
        ThemeLabels(
            current = viewModel.themeMode,
            onSelect = { viewModel.setTheme(it) }
        )

        // History
        Text(
            text = "History",
            fontSize = 12.sp,
            color = onSurface.copy(alpha = 0.35f),
            fontWeight = FontWeight.Medium
        )
        if (viewModel.sessions.isEmpty()) {
            Text(
                text = "No sessions yet — finish a workout to see it here",
                fontSize = 11.sp,
                color = onSurface.copy(alpha = 0.2f)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                viewModel.sessions.forEach { session ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${session.duration_minutes}min · ${session.rounds_completed} rounds",
                            fontSize = 11.sp,
                            color = onSurface.copy(alpha = 0.5f)
                        )
                        Text(
                            text = formatTimestamp(session.start_time),
                            fontSize = 11.sp,
                            color = onSurface.copy(alpha = 0.3f)
                        )
                    }
                }
            }
        }

        // Done
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss) {
                Text("Done", fontWeight = FontWeight(600))
            }
        }
    }
}

private fun formatTimestamp(epochMillis: Long): String {
    val seconds = epochMillis / 1000
    val t = seconds % 86400
    val h = t / 3600
    val m = (t % 3600) / 60
    return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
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
