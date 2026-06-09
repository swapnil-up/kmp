package com.localscribe.features.home

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kmp.theme.NeoButton

@Composable
fun HomeScreen(
    onNavigateToRecording: () -> Unit,
    onNavigateToTranscribing: (String) -> Unit,
) {
    val importLauncher = rememberAudioImportLauncher(
        onFileImported = { path -> onNavigateToTranscribing(path) }
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(88.dp)
                .border(2.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "\uD83C\uDF99",
                    fontSize = 36.sp,
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = "LocalScribe",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Offline speech-to-text.\nNo accounts. No cloud. Private.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.weight(1.5f))

        NeoButton(
            onClick = onNavigateToRecording,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Text(
                "\u25CF  Start Recording",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Spacer(Modifier.height(12.dp))

        Surface(
            modifier = Modifier.fillMaxWidth().height(48.dp)
                .clickable { importLauncher() }
                .border(2.5.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Text(
                "Import Audio File",
                modifier = Modifier.padding(vertical = 12.dp).fillMaxWidth(),
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}
