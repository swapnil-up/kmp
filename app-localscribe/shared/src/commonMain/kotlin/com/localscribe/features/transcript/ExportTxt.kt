package com.localscribe.features.transcript

import androidx.compose.runtime.Composable

@Composable
expect fun rememberExportTxtLauncher(
    content: String,
    filename: String,
): () -> Unit
