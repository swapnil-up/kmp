package org.example.kmp.timer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun TimerScreen(viewModel: FlowTimerViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var page by remember { mutableStateOf(TimerPage.Idle) }
    var showExitDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        if (page != TimerPage.Settings && page != TimerPage.Help) {
            page = when (state) {
                is TimerState.Idle -> TimerPage.Idle
                is TimerState.Starting -> TimerPage.CountIn
                is TimerState.Running -> TimerPage.Running
                is TimerState.Finished -> TimerPage.Finished
            }
        }
    }

    DisposableEffect(page, state) {
        FlowTimerViewModel.backPressHandler.callback = when {
            page == TimerPage.Settings || page == TimerPage.Help -> {
                { page = TimerPage.Idle }
            }
            state is TimerState.Finished -> {
                { viewModel.reset() }
            }
            state !is TimerState.Idle -> {
                { showExitDialog = true }
            }
            else -> null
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

    Box(modifier = Modifier.fillMaxSize().safeContentPadding()) {
        val showBack = page in setOf(
            TimerPage.CountIn, TimerPage.Running, TimerPage.Finished
        )
        if (showBack) {
            IconButton(
                onClick = {
                    if (state is TimerState.Finished) {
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
                Text(
                    text = "←",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Light,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                )
            }
        }

        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val isPageNav = targetState in setOf(
                    TimerPage.Settings, TimerPage.Help
                ) || initialState in setOf(TimerPage.Settings, TimerPage.Help)
                if (isPageNav) {
                    (slideInHorizontally { it / 4 } togetherWith
                            slideOutHorizontally { -it / 4 }).using(
                        SizeTransform(clip = false)
                    )
                } else {
                    fadeIn(tween(250)) togetherWith fadeOut(tween(150))
                }
            },
            label = "timer"
        ) { currentPage ->
            when (currentPage) {
                TimerPage.Idle -> IdleScreen(
                    viewModel = viewModel,
                    onSettings = { page = TimerPage.Settings },
                    onHelp = { page = TimerPage.Help }
                )
                TimerPage.CountIn -> StartingScreen(
                    count = (state as? TimerState.Starting)?.count ?: 0
                )
                TimerPage.Running -> RunningScreen(
                    state = state as? TimerState.Running ?: return@AnimatedContent,
                    onAddRound = { viewModel.addExtraRound() }
                )
                TimerPage.Finished -> FinishedScreen(
                    state = state as? TimerState.Finished ?: return@AnimatedContent
                )
                TimerPage.Settings -> SettingsScreen(
                    viewModel = viewModel,
                    onBack = { page = TimerPage.Idle }
                )
                TimerPage.Help -> HelpScreen(
                    onBack = { page = TimerPage.Idle }
                )
            }
        }
    }
}
