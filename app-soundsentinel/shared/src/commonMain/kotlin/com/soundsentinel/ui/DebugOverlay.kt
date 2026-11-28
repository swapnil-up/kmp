package com.soundsentinel.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kmp.theme.NeoCard

@Composable
fun DebugOverlay(
    rawLevel: Float,
    smoothedLevel: Float,
    triggerThreshold: Float,
    releaseThreshold: Float,
    isTriggered: Boolean,
) {
    NeoCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Text(
                text = "Debug",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))

            val triggerLabel = if (isTriggered) "YES" else "NO"
            val triggerColor = if (isTriggered) Color(0xFFF44336) else Color(0xFF4CAF50)

            Row(modifier = Modifier.fillMaxWidth()) {
                DebugLabel("Raw", rawLevel)
                Spacer(Modifier.width(8.dp))
                DebugLabel("Smoothed", smoothedLevel)
                Spacer(Modifier.width(8.dp))
                DebugLabel("Trigger", triggerThreshold)
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DebugLabel("Release", releaseThreshold)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Decision: ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                )
                Text(
                    text = triggerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = triggerColor,
                )
            }
        }
    }
}

@Composable
private fun RowScope.DebugLabel(label: String, value: Float) {
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        )
        Text(
            text = formatFixed4(value),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Formats a value with four decimal places.
 *
 * `String.format` is a JVM-only API and is unavailable in Kotlin/Native
 * common code, so the rounding is done explicitly.
 */
private fun formatFixed4(value: Float): String {
    // Round to four decimal places first, then split into whole and fraction
    // parts. `trunc` does not exist in the common stdlib, so the whole part is
    // taken by truncation toward zero via `toLong`.
    val scaled = kotlin.math.round(value * 10_000f)
    val negative = scaled < 0f
    val absolute = kotlin.math.abs(scaled)
    val whole = (absolute / 10_000f).toLong()
    val fraction = (absolute - whole * 10_000f).toLong()
    val sign = if (negative) "-" else ""
    return "$sign$whole.${fraction.toString().padStart(4, '0')}"
}
