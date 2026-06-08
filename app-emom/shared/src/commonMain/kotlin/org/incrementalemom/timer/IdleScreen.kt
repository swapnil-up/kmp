package org.incrementalemom.timer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.incrementalemom.theme.Dims

@Composable
fun IdleScreen(
    viewModel: FlowTimerViewModel,
    onSettings: () -> Unit,
    onHelp: () -> Unit
) {
    var minutes by remember { mutableStateOf(viewModel.durationMinutes.toString()) }
    val onSurface = MaterialTheme.colorScheme.onSurface

    Box(modifier = Modifier.fillMaxSize().imePadding()) {
        IconButton(
            onClick = onSettings,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(Dims.sm)
                .semantics { contentDescription = Strings.SETTINGS_ICON_DESC }
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = null,
                tint = onSurface.copy(alpha = 0.25f)
            )
        }

        IconButton(
            onClick = onHelp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(Dims.sm)
                .semantics { contentDescription = Strings.HELP_ICON_DESC }
        ) {
            Icon(
                imageVector = Icons.Filled.Help,
                contentDescription = null,
                tint = onSurface.copy(alpha = 0.25f)
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(Modifier.weight(2f))

            Text(
                text = Strings.EMOM,
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 4.sp,
                color = onSurface.copy(alpha = 0.35f)
            )

            Spacer(Modifier.height(Dims.md))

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
                textStyle = MaterialTheme.typography.displaySmall.copy(
                    textAlign = TextAlign.Center,
                    color = onSurface
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = onSurface.copy(alpha = 0.12f),
                    focusedBorderColor = onSurface.copy(alpha = 0.3f),
                    cursorColor = onSurface.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .width(180.dp)
                    .semantics { contentDescription = Strings.DURATION_FIELD_DESC }
            )

            Spacer(Modifier.height(Dims.md))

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
                modifier = Modifier
                    .height(52.dp)
                    .width(180.dp)
                    .semantics { contentDescription = Strings.START_BUTTON_DESC }
            ) {
                Text(
                    Strings.START,
                    style = MaterialTheme.typography.labelLarge,
                    letterSpacing = 1.sp
                )
            }

            Spacer(Modifier.weight(1f))
        }
    }
}
