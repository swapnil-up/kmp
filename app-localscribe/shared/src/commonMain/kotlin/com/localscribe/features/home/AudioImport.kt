package com.localscribe.features.home

import androidx.compose.runtime.Composable

@Composable
expect fun rememberAudioImportLauncher(
    onFileImported: (String) -> Unit,
): () -> Unit
