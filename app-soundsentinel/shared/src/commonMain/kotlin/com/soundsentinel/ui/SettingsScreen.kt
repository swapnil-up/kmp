package com.soundsentinel.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import com.kmp.support.SupportLinkCard
import com.kmp.theme.CoreIcons
import org.jetbrains.compose.resources.painterResource
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kmp.theme.NeoCard
import com.kmp.engine.audio.Settings
import kotlin.math.ln
import kotlin.math.pow

@Composable
fun SettingsScreen(
    settings: Settings,
    onUpdateSettings: (Settings) -> Unit,
    onClose: () -> Unit,
) {
    var sensitivity by remember { mutableStateOf(thresholdToSensitivity(settings.triggerThreshold)) }
    var releaseRatio by remember {
        val ratio = if (settings.triggerThreshold > 0f) {
            (settings.releaseThreshold / settings.triggerThreshold).coerceIn(0.1f, 0.8f)
        } else {
            0.4f
        }
        mutableStateOf(ratio)
    }
    var tailSecs by remember { mutableStateOf(settings.tailTimeoutMs / 1000f) }
    var retentionDays by remember { mutableStateOf(settings.retentionDays.toFloat()) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
            IconButton(onClick = {
                val actualTrigger = sensitivityToThreshold(sensitivity)
                onUpdateSettings(Settings(
                    triggerThreshold = actualTrigger,
                    releaseThreshold = actualTrigger * releaseRatio,
                    tailTimeoutMs = (tailSecs * 1000).toLong(),
                    storageLimitMb = settings.storageLimitMb,
                    retentionDays = retentionDays.toInt(),
                ))
                onClose()
            }) {
                Icon(painterResource(CoreIcons.Check), contentDescription = "Confirm", tint = MaterialTheme.colorScheme.onSurface)
            }
        }

        Spacer(Modifier.height(32.dp))

        Text("Sensitivity", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Higher = detects quieter sounds. Lower = only loud sounds trigger.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Slider(
            value = sensitivity,
            onValueChange = { sensitivity = it },
            valueRange = 0f..1f,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Low",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${(sensitivity * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Max",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(24.dp))

        Text("Release Hysteresis", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Higher = recording holds longer during pauses. Lower = releases faster.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Slider(
            value = releaseRatio,
            onValueChange = { releaseRatio = it },
            valueRange = 0.1f..0.8f,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Tight",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${(releaseRatio * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Relaxed",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(24.dp))

        Text("Tail Duration", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Seconds of silence before recording ends.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Slider(
            value = tailSecs,
            onValueChange = { tailSecs = it },
            valueRange = 1f..30f,
            steps = 28,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
        Text(
            text = "${tailSecs.toInt()}s",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(24.dp))

        Text("Retention Period", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Days to keep recordings before auto-delete.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Slider(
            value = retentionDays,
            onValueChange = { retentionDays = it },
            valueRange = 1f..365f,
            steps = 363,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
        Text(
            text = "${retentionDays.toInt()} days",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(24.dp))

        NeoCard(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text(
                    text = "Storage",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Limit: ${settings.storageLimitMb} MB",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Retention: ${settings.retentionDays} days",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Pre-buffer: ${settings.preBufferCapacity / 16000}s",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        SupportLinkCard(
            message = "SoundSentinel is free and open source. "
                + "If it is useful to you, supporting development keeps it that way.",
        )

        Spacer(Modifier.height(24.dp))
    }
}

private fun sensitivityToThreshold(sensitivity: Float): Float {
    val s = sensitivity.coerceIn(0f, 1f)
    return 0.50f * (0.002f.pow(s))
}

private fun thresholdToSensitivity(threshold: Float): Float {
    if (threshold <= 0f) return 1f
    if (threshold >= 0.50f) return 0f
    return (ln(threshold / 0.50f) / ln(0.002f)).coerceIn(0f, 1f)
}
