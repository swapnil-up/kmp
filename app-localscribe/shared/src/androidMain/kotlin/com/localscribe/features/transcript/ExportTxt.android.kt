package com.localscribe.features.transcript

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberExportTxtLauncher(
    content: String,
    filename: String,
): () -> Unit {
    val context: Context = LocalContext.current
    val currentContent = rememberUpdatedState(content)
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(currentContent.value.toByteArray(Charsets.UTF_8))
                }
            } catch (_: Exception) { }
        }
    }
    return { launcher.launch(filename) }
}
