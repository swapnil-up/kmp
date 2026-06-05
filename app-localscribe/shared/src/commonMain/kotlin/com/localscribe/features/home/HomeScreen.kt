package com.localscribe.features.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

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
        verticalArrangement = Arrangement.Center,
    ) {
        Button(onClick = onNavigateToRecording) {
            Text("Start Recording")
        }
        FilledTonalButton(
            onClick = { importLauncher() },
            modifier = Modifier.padding(top = 12.dp),
        ) {
            Text("Import Audio")
        }
    }
}
