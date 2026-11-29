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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import com.kmp.support.SupportLinkCard
import com.kmp.theme.NeoDims
import com.kmp.theme.NeoSectionHeader
import org.incrementalemom.theme.Dims

@Composable
fun SettingsScreen(
    viewModel: FlowTimerViewModel,
    onBack: () -> Unit
) {
    var countInText by remember { mutableStateOf(viewModel.countInSeconds.toString()) }
    val onSurface = MaterialTheme.colorScheme.onSurface

    LaunchedEffect(Unit) { viewModel.loadSessions() }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dims.sm, vertical = Dims.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.semantics { contentDescription = Strings.SETTINGS_BACK_DESC }
            ) {
                ArrowBackIcon(tint = onSurface)
            }
            Spacer(Modifier.width(Dims.sm))
            Text(
                text = Strings.SETTINGS_TITLE,
                style = MaterialTheme.typography.titleMedium,
                color = onSurface
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dims.md)
        ) {
            NeoSectionHeader(Strings.TIMER_SECTION)
            Spacer(Modifier.height(Dims.sm))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dims.sm + 4.dp)
            ) {
                Text(
                    text = Strings.COUNT_IN,
                    style = MaterialTheme.typography.bodySmall,
                    color = onSurface.copy(alpha = 0.5f)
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
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = onSurface
                    ),
                    suffix = {
                        Text(
                            Strings.SECONDS_SUFFIX,
                            style = MaterialTheme.typography.bodySmall,
                            color = onSurface.copy(alpha = 0.3f)
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = onSurface.copy(alpha = 0.12f),
                        focusedBorderColor = onSurface.copy(alpha = 0.3f),
                        cursorColor = onSurface.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .width(80.dp)
                        .semantics { contentDescription = Strings.COUNT_IN_DESC }
                )
            }

            Spacer(Modifier.height(Dims.md))

            Text(
                text = Strings.WARNINGS,
                style = MaterialTheme.typography.bodySmall,
                color = onSurface.copy(alpha = 0.5f)
            )
            Spacer(Modifier.height(Dims.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(Dims.sm)) {
                listOf(5, 10, 15, 30).forEach { seconds ->
                    val isActive = seconds in viewModel.activeWarnings
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isActive) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .border(
                                width = NeoDims.border,
                                color = if (isActive) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { viewModel.toggleWarning(seconds) }
                            .padding(horizontal = 12.dp, vertical = Dims.sm)
                            .semantics {
                                contentDescription = Strings.warningDesc(seconds, isActive)
                            }
                    ) {
                        Text(
                            text = "${seconds}s",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isActive) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                onSurface.copy(alpha = 0.5f)
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(Dims.lg))
            HorizontalDivider(color = onSurface.copy(alpha = 0.08f))
            Spacer(Modifier.height(Dims.md))

            NeoSectionHeader(Strings.ALERTS_SECTION)
            Spacer(Modifier.height(Dims.sm))

            SettingsToggle(
                label = Strings.SOUND,
                enabled = viewModel.soundEnabled,
                onToggle = { viewModel.toggleSound() }
            )
            Spacer(Modifier.height(Dims.sm))
            SettingsToggle(
                label = Strings.HAPTIC,
                enabled = viewModel.hapticEnabled,
                onToggle = { viewModel.toggleHaptic() }
            )
            Spacer(Modifier.height(Dims.sm))
            SettingsToggle(
                label = Strings.KEEP_SCREEN_ON,
                enabled = viewModel.keepScreenOn,
                onToggle = { viewModel.toggleKeepScreenOn() }
            )

            Spacer(Modifier.height(Dims.lg))
            HorizontalDivider(color = onSurface.copy(alpha = 0.08f))
            Spacer(Modifier.height(Dims.md))

            NeoSectionHeader(Strings.APPEARANCE_SECTION)
            Spacer(Modifier.height(Dims.sm))

            Text(
                text = Strings.THEME,
                style = MaterialTheme.typography.bodySmall,
                color = onSurface.copy(alpha = 0.5f)
            )
            Spacer(Modifier.height(Dims.sm))
            ThemeLabels(
                current = viewModel.themeMode,
                onSelect = { viewModel.setTheme(it) }
            )

            Spacer(Modifier.height(Dims.lg))
            HorizontalDivider(color = onSurface.copy(alpha = 0.08f))
            Spacer(Modifier.height(Dims.md))

            NeoSectionHeader(Strings.HISTORY_SECTION)
            Spacer(Modifier.height(Dims.sm))

            if (viewModel.sessions.isEmpty()) {
                Text(
                    text = Strings.NO_SESSIONS,
                    style = MaterialTheme.typography.bodySmall,
                    color = onSurface.copy(alpha = 0.2f)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(Dims.xs)) {
                    viewModel.sessions.forEach { session ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = Strings.sessionLabel(session.duration_minutes.toInt(), session.rounds_completed.toInt()),
                                style = MaterialTheme.typography.bodySmall,
                                color = onSurface.copy(alpha = 0.5f)
                            )
                            Text(
                                text = formatTimestamp(session.start_time),
                                style = MaterialTheme.typography.bodySmall,
                                color = onSurface.copy(alpha = 0.3f)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(Dims.xl))

            Spacer(Modifier.height(Dims.md))
            HorizontalDivider(color = onSurface.copy(alpha = 0.08f))
            Spacer(Modifier.height(Dims.md))

            SupportLinkCard(
                message = "EMOM is free and open source. "
                    + "If it is useful to you, supporting development keeps it that way.",
            )

            Spacer(Modifier.height(Dims.xl))
        }
    }
}

@Composable
private fun SettingsToggle(
    label: String,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    val onSurface = MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NeoDims.radiusCard))
            .border(NeoDims.border, MaterialTheme.colorScheme.outline, RoundedCornerShape(NeoDims.radiusCard))
            .clickable(onClick = onToggle)
            .padding(horizontal = Dims.md, vertical = Dims.sm)
            .semantics { contentDescription = Strings.toggleDesc(label, enabled) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = onSurface.copy(alpha = 0.5f)
        )
        Text(
            text = if (enabled) Strings.ON else Strings.OFF,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (enabled) FontWeight.SemiBold else FontWeight.Normal,
            color = if (enabled) onSurface.copy(alpha = 0.7f) else onSurface.copy(alpha = 0.25f)
        )
    }
}

@Composable
private fun ThemeLabels(current: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    val onSurface = MaterialTheme.colorScheme.onSurface

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ThemeMode.entries.forEach { mode ->
            val isActive = mode == current
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                        else Color.Transparent
                    )
                    .border(
                        width = NeoDims.border,
                        color = if (isActive) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp)
                    )
                    .clickable { onSelect(mode) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = mode.name,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isActive) onSurface else onSurface.copy(alpha = 0.35f)
                )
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
