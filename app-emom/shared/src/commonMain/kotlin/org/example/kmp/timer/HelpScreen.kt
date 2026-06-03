package org.example.kmp.timer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.example.kmp.theme.Dims

@Composable
fun HelpScreen(onBack: () -> Unit) {
    val onSurface = MaterialTheme.colorScheme.onSurface

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dims.sm, vertical = Dims.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.semantics { contentDescription = "Back to timer" }
            ) {
                Text(
                    text = "←",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Light,
                    color = onSurface
                )
            }
            Spacer(Modifier.width(Dims.sm))
            Text(
                text = "What is EMOM?",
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
            Text(
                text = "EMOM stands for \"Every Minute on the Minute\". " +
                        "At the start of each minute, you perform a set of exercises. " +
                        "Any time left in that minute is your rest period.",
                style = MaterialTheme.typography.bodyLarge,
                color = onSurface.copy(alpha = 0.7f)
            )

            Spacer(Modifier.height(Dims.lg))
            HorizontalDivider(color = onSurface.copy(alpha = 0.08f))
            Spacer(Modifier.height(Dims.md))

            Text(
                text = "How the timer works",
                style = MaterialTheme.typography.titleMedium,
                color = onSurface
            )
            Spacer(Modifier.height(Dims.sm))

            HelpItem("Minutes", "Total workout duration (1–99)")
            HelpItem("Count-in", "Seconds before the first round starts. Audio plays on the last 3 ticks.")
            HelpItem("Warnings", "Optional mid-round alerts at 5s, 10s, 15s, or 30s")
            HelpItem("Round counter", "Shows current round / total rounds")
            HelpItem("+ add minute", "Extends the workout by one extra round while running")
            HelpItem("Settings (...)", "Configure count-in, warnings, sound, haptic, theme, and view history")

            Spacer(Modifier.height(Dims.lg))
            HorizontalDivider(color = onSurface.copy(alpha = 0.08f))
            Spacer(Modifier.height(Dims.md))

            Text(
                text = "Tips",
                style = MaterialTheme.typography.titleMedium,
                color = onSurface
            )
            Spacer(Modifier.height(Dims.sm))

            Text(
                text = "• Set up to 99 minutes total duration",
                style = MaterialTheme.typography.bodyLarge,
                color = onSurface.copy(alpha = 0.7f)
            )
            Text(
                text = "• Count-in can be as short as 3 seconds or as long as 60 seconds",
                style = MaterialTheme.typography.bodyLarge,
                color = onSurface.copy(alpha = 0.7f)
            )
            Text(
                text = "• Multiple warnings can be active at the same time",
                style = MaterialTheme.typography.bodyLarge,
                color = onSurface.copy(alpha = 0.7f)
            )

            Spacer(Modifier.height(Dims.xxl))
        }
    }
}

@Composable
private fun HelpItem(label: String, description: String) {
    val onSurface = MaterialTheme.colorScheme.onSurface

    Row(modifier = Modifier.padding(vertical = Dims.xs)) {
        Text(
            text = "• $label — ",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            color = onSurface.copy(alpha = 0.7f)
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = onSurface.copy(alpha = 0.5f)
        )
    }
}
