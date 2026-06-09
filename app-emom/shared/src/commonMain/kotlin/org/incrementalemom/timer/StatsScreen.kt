package org.incrementalemom.timer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.incrementalemom.theme.Dims

@Composable
fun StatsScreen(
    viewModel: FlowTimerViewModel,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) { viewModel.loadSessions() }
    val sessions = viewModel.sessions

    if (sessions.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = Strings.STATS_NO_DATA,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f)
            )
        }
    } else {
        val maxVal = remember(sessions) {
            sessions.maxOf { maxOf(it.duration_minutes, it.rounds_completed) }.toFloat()
        }

        Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dims.md)
        ) {
            Spacer(Modifier.height(Dims.lg))
            Text(
                text = Strings.STATS_TITLE,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(Dims.lg))

            sessions.forEachIndexed { index, session ->
                SessionBars(
                    planned = session.duration_minutes.toInt(),
                    actual = session.rounds_completed.toInt(),
                    maxVal = maxVal,
                    isFirst = index == 0
                )
                if (index < sessions.lastIndex) {
                    Spacer(Modifier.height(Dims.sm))
                    HorizontalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.06f))
                    Spacer(Modifier.height(Dims.sm))
                }
            }
            Spacer(Modifier.height(Dims.xl))
        }
    }
}

@Composable
private fun SessionBars(
    planned: Int,
    actual: Int,
    maxVal: Float,
    isFirst: Boolean
) {
    val onSurface = MaterialTheme.colorScheme.onBackground

    Column {
        Text(
            text = formatTimestampForStats(planned, actual),
            style = MaterialTheme.typography.labelSmall,
            color = onSurface.copy(alpha = 0.3f)
        )
        Spacer(Modifier.height(Dims.sm))

        BarRow(
            label = Strings.STATS_PLANNED,
            value = planned,
            maxVal = maxVal,
            color = onSurface.copy(alpha = 0.25f),
            valueColor = onSurface.copy(alpha = 0.5f)
        )
        Spacer(Modifier.height(Dims.xs))
        BarRow(
            label = Strings.STATS_ACTUAL,
            value = actual,
            maxVal = maxVal,
            color = onSurface,
            valueColor = onSurface
        )
    }
}

@Composable
private fun BarRow(
    label: String,
    value: Int,
    maxVal: Float,
    color: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    val fraction = if (maxVal > 0f) value.toFloat() / maxVal else 0f
    val maxBarWidth = 200.dp

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dims.sm)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
            modifier = Modifier.width(48.dp)
        )
        Box(
            modifier = Modifier
                .width(maxBarWidth * fraction)
                .height(12.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(
            text = "${value}",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

private fun formatTimestampForStats(planned: Int, actual: Int): String {
    val diff = actual - planned
    return when {
        diff > 0 -> "${planned} → ${actual} min (+$diff)"
        diff < 0 -> "${planned} → ${actual} min ($diff)"
        else -> "${planned} min"
    }
}
