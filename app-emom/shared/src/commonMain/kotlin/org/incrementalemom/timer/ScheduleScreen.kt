package org.incrementalemom.timer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.kmp.theme.NeoButton
import org.incrementalemom.theme.Dims

@Composable
fun ScheduleScreen(
    viewModel: FlowTimerViewModel,
    onStartSession: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val config = viewModel.scheduleConfig
    val currentIndex = viewModel.currentSessionIndex
    val intervals = config.sessionIntervals
    val hasSchedule = intervals.isNotEmpty()

    var editing by remember { mutableStateOf(!hasSchedule) }
    var startText by remember(config) { mutableStateOf(config.startDuration.toString()) }
    var endText by remember(config) { mutableStateOf(config.endDuration.toString()) }
    var stepText by remember(config) { mutableStateOf(config.decrement.toString()) }

    val previewConfig = remember(startText, endText, stepText) {
        val s = startText.toIntOrNull()?.coerceIn(10, 300) ?: 60
        val e = endText.toIntOrNull()?.coerceIn(5, s) ?: 30
        val d = stepText.toIntOrNull()?.coerceIn(1, 30) ?: 3
        DensityConfig(startDuration = s, endDuration = e, decrement = d)
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dims.md)
    ) {
        Spacer(Modifier.height(Dims.lg))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = Strings.SCHEDULE_TITLE,
                style = MaterialTheme.typography.titleMedium,
                color = onSurface
            )
            if (hasSchedule && !editing) {
                Text(
                    text = "Edit",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable { editing = true }
                        .padding(4.dp)
                )
            }
        }

        Spacer(Modifier.height(Dims.md))

        if (editing) {
            Text(
                text = "Start → End − Step",
                style = MaterialTheme.typography.bodySmall,
                color = onSurface.copy(alpha = 0.4f)
            )
            Spacer(Modifier.height(Dims.sm))

            Row(
                horizontalArrangement = Arrangement.spacedBy(Dims.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScheduleField(
                    value = startText,
                    onValueChange = { v -> startText = v.filter { it.isDigit() }.take(3) },
                    label = Strings.SCHEDULE_START,
                    description = Strings.SCHEDULE_START_DESC
                )
                Text("→", style = MaterialTheme.typography.bodyLarge, color = onSurface.copy(alpha = 0.3f))
                ScheduleField(
                    value = endText,
                    onValueChange = { v -> endText = v.filter { it.isDigit() }.take(3) },
                    label = Strings.SCHEDULE_END,
                    description = Strings.SCHEDULE_END_DESC
                )
                Text("−", style = MaterialTheme.typography.bodyLarge, color = onSurface.copy(alpha = 0.3f))
                ScheduleField(
                    value = stepText,
                    onValueChange = { v -> stepText = v.filter { it.isDigit() }.take(2) },
                    label = Strings.SCHEDULE_STEP,
                    description = Strings.SCHEDULE_STEP_DESC
                )
            }

            Spacer(Modifier.height(Dims.sm))

            val sessions = previewConfig.totalSessions
            Text(
                text = "$sessions ${Strings.SCHEDULE_SESSIONS}",
                style = MaterialTheme.typography.bodySmall,
                color = onSurface.copy(alpha = 0.4f)
            )

            Spacer(Modifier.height(Dims.md))

            NeoButton(
                onClick = {
                    viewModel.updateScheduleConfig(previewConfig)
                    editing = false
                },
                modifier = Modifier
                    .height(48.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    if (hasSchedule) "Save" else Strings.SCHEDULE_CREATE,
                    style = MaterialTheme.typography.labelLarge,
                    letterSpacing = 1.sp
                )
            }
        } else {
            if (currentIndex >= intervals.size) {
                Text(
                    text = Strings.SCHEDULE_COMPLETED_ALL,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                intervals.forEachIndexed { index, interval ->
                    val status = when {
                        index < currentIndex -> SessionStatus.DONE
                        index == currentIndex -> SessionStatus.CURRENT
                        else -> SessionStatus.LOCKED
                    }
                    val reps = (viewModel.durationMinutes * 60) / interval

                    SessionRow(
                        index = index,
                        interval = interval,
                        reps = reps,
                        status = status,
                        onClick = {
                            if (status == SessionStatus.CURRENT) {
                                onStartSession(index)
                            }
                        }
                    )

                    if (index < intervals.lastIndex) {
                        Spacer(Modifier.height(Dims.sm))
                    }
                }
            }
        }

        Spacer(Modifier.height(Dims.xl))
    }
}

private enum class SessionStatus { DONE, CURRENT, LOCKED }

@Composable
private fun SessionRow(
    index: Int,
    interval: Int,
    reps: Int,
    status: SessionStatus,
    onClick: () -> Unit
) {
    val onSurface = MaterialTheme.colorScheme.onBackground

    val bgColor = when (status) {
        SessionStatus.CURRENT -> MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
        SessionStatus.DONE -> Color.Transparent
        SessionStatus.LOCKED -> Color.Transparent
    }
    val borderColor = when (status) {
        SessionStatus.CURRENT -> MaterialTheme.colorScheme.primary
        SessionStatus.DONE -> MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
        SessionStatus.LOCKED -> MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
    }
    val textColor = when (status) {
        SessionStatus.CURRENT -> onSurface
        SessionStatus.DONE -> onSurface.copy(alpha = 0.4f)
        SessionStatus.LOCKED -> onSurface.copy(alpha = 0.2f)
    }
    val labelColor = when (status) {
        SessionStatus.CURRENT -> MaterialTheme.colorScheme.primary
        SessionStatus.DONE -> onSurface.copy(alpha = 0.3f)
        SessionStatus.LOCKED -> onSurface.copy(alpha = 0.15f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor, RoundedCornerShape(12.dp))
            .border(
                com.kmp.theme.NeoDims.border,
                borderColor,
                RoundedCornerShape(12.dp)
            )
            .clickable(enabled = status == SessionStatus.CURRENT) { onClick() }
            .padding(horizontal = Dims.md, vertical = Dims.sm + 2.dp)
            .semantics {
                contentDescription = "${Strings.SCHEDULE_SESSION_PREFIX}${index + 1}, ${interval}s intervals"
            },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "${Strings.SCHEDULE_SESSION_PREFIX}${index + 1}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (status == SessionStatus.CURRENT) FontWeight.Bold else FontWeight.Normal,
                color = textColor
            )
            Text(
                text = "${interval}${Strings.SCHEDULE_INTERVAL_SUFFIX}",
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.6f)
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${Strings.SCHEDULE_REPS_PREFIX}${reps}${Strings.SCHEDULE_REPS_SUFFIX}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = textColor
            )
            Text(
                text = when (status) {
                    SessionStatus.CURRENT -> Strings.SCHEDULE_CURRENT
                    SessionStatus.DONE -> Strings.SCHEDULE_DONE
                    SessionStatus.LOCKED -> Strings.SCHEDULE_LOCKED
                },
                style = MaterialTheme.typography.labelSmall,
                color = labelColor
            )
        }
    }
}

@Composable
private fun ScheduleField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    description: String
) {
    val onSurface = MaterialTheme.colorScheme.onSurface

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.headlineMedium.copy(
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                color = onSurface
            ),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                focusedBorderColor = MaterialTheme.colorScheme.outline,
                cursorColor = onSurface.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .width(72.dp)
                .semantics { contentDescription = description }
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = onSurface.copy(alpha = 0.35f)
        )
    }
}
