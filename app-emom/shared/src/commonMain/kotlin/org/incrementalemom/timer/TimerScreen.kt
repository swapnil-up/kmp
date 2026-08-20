package org.incrementalemom.timer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.incrementalemom.navigationBarBottomDp

@Composable
fun TimerScreen(viewModel: FlowTimerViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var page by remember { mutableStateOf(TimerPage.Idle) }
    var showExitDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(AppTab.Timer) }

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

    DisposableEffect(page, state, selectedTab) {
        viewModel.backPressHandler.callback = when {
            selectedTab == AppTab.Stats || selectedTab == AppTab.Schedule -> {
                { selectedTab = AppTab.Timer }
            }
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
        onDispose { viewModel.backPressHandler.callback = null }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(Strings.EXIT_DIALOG_TITLE) },
            text = { Text(Strings.EXIT_DIALOG_BODY) },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    viewModel.reset()
                }) { Text(Strings.EXIT) }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) { Text(Strings.CANCEL) }
            }
        )
    }

    Scaffold(
        bottomBar = {
            val onSurface = MaterialTheme.colorScheme.onSurface
            Surface(
                tonalElevation = 0.dp,
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth().padding(bottom = navigationBarBottomDp().dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TabItem(
                        selected = selectedTab == AppTab.Timer,
                        onClick = { selectedTab = AppTab.Timer },
                        icon = { PlayArrowIcon(tint = it) },
                        label = Strings.NAV_TIMER,
                        onSurface = onSurface
                    )
                    TabItem(
                        selected = selectedTab == AppTab.Schedule,
                        onClick = { selectedTab = AppTab.Schedule },
                        icon = { ScheduleIcon(tint = it) },
                        label = Strings.NAV_SCHEDULE,
                        onSurface = onSurface
                    )
                    TabItem(
                        selected = selectedTab == AppTab.Stats,
                        onClick = { selectedTab = AppTab.Stats },
                        icon = { ListIcon(tint = it) },
                        label = Strings.NAV_STATS,
                        onSurface = onSurface
                    )
                }
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            AppTab.Timer -> TimerContent(
                viewModel = viewModel,
                state = state,
                page = page,
                onPageChange = { page = it },
                onShowExitDialog = { showExitDialog = it },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
            AppTab.Schedule -> ScheduleScreen(
                viewModel = viewModel,
                onStartSession = { index ->
                    viewModel.startSession(index)
                    selectedTab = AppTab.Timer
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .safeContentPadding()
            )
            AppTab.Stats -> StatsScreen(
                viewModel = viewModel,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .safeContentPadding()
            )
        }
    }
}

@Composable
private fun RowScope.TabItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
    label: String,
    onSurface: Color
) {
    val tint = if (selected) onSurface else onSurface.copy(alpha = 0.3f)
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            icon(tint)
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint
            )
        }
    }
}

@Composable
private fun TimerContent(
    viewModel: FlowTimerViewModel,
    state: TimerState,
    page: TimerPage,
    onPageChange: (TimerPage) -> Unit,
    onShowExitDialog: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.safeContentPadding()) {
        val showBack = page in setOf(
            TimerPage.CountIn, TimerPage.Running, TimerPage.Finished
        )
        if (showBack) {
            IconButton(
                onClick = {
                    if (state is TimerState.Finished) {
                        viewModel.reset()
                    } else {
                        onShowExitDialog(true)
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .semantics { contentDescription = Strings.BACK_DESC }
            ) {
                ArrowBackIcon(
                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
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
                    onSettings = { onPageChange(TimerPage.Settings) },
                    onHelp = { onPageChange(TimerPage.Help) }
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
                    onBack = { onPageChange(TimerPage.Idle) }
                )
                TimerPage.Help -> HelpScreen(
                    onBack = { onPageChange(TimerPage.Idle) }
                )
            }
        }
    }
}
