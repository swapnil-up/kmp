package org.incrementalemom.timer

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.incrementalemom.theme.Dims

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
                modifier = Modifier.semantics { contentDescription = Strings.HELP_BACK_DESC }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = onSurface
                )
            }
            Spacer(Modifier.width(Dims.sm))
            Text(
                text = Strings.HELP_TITLE,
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
                text = Strings.HELP_INTRO,
                style = MaterialTheme.typography.bodyLarge,
                color = onSurface.copy(alpha = 0.7f)
            )

            Spacer(Modifier.height(Dims.lg))
            HorizontalDivider(color = onSurface.copy(alpha = 0.08f))
            Spacer(Modifier.height(Dims.md))

            Text(
                text = Strings.HOW_TITLE,
                style = MaterialTheme.typography.titleMedium,
                color = onSurface
            )
            Spacer(Modifier.height(Dims.sm))

            HelpItem(Strings.HELP_MINUTES, Strings.HELP_MINUTES_DESC)
            HelpItem(Strings.HELP_COUNT_IN, Strings.HELP_COUNT_IN_DESC)
            HelpItem(Strings.HELP_WARNINGS, Strings.HELP_WARNINGS_DESC)
            HelpItem(Strings.HELP_ROUNDS, Strings.HELP_ROUNDS_DESC)
            HelpItem(Strings.HELP_ADD, Strings.HELP_ADD_DESC)
            HelpItem(Strings.HELP_SETTINGS, Strings.HELP_SETTINGS_DESC)

            Spacer(Modifier.height(Dims.lg))
            HorizontalDivider(color = onSurface.copy(alpha = 0.08f))
            Spacer(Modifier.height(Dims.md))

            Text(
                text = Strings.TIPS_TITLE,
                style = MaterialTheme.typography.titleMedium,
                color = onSurface
            )
            Spacer(Modifier.height(Dims.sm))

            Text(
                text = Strings.TIP_1,
                style = MaterialTheme.typography.bodyLarge,
                color = onSurface.copy(alpha = 0.7f)
            )
            Text(
                text = Strings.TIP_2,
                style = MaterialTheme.typography.bodyLarge,
                color = onSurface.copy(alpha = 0.7f)
            )
            Text(
                text = Strings.TIP_3,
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
            text = "• ",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            color = onSurface.copy(alpha = 0.7f)
        )
        Text(
            text = Strings.helpItem(label, description),
            style = MaterialTheme.typography.bodyLarge,
            color = onSurface.copy(alpha = 0.5f)
        )
    }
}
