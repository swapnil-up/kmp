package com.localscribe.features.home

import android.content.Context
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import java.io.File

@Composable
actual fun rememberAudioImportLauncher(
    onFileImported: (String) -> Unit,
): () -> Unit {
    val context: Context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val originalName = queryDisplayName(context, uri) ?: "imported.m4a"
            val dir = File(context.filesDir, "recordings").also { it.mkdirs() }
            val dest = File(dir, originalName).also {
                var counter = 1
                while (it.exists()) {
                    val dot = originalName.lastIndexOf('.')
                    val name = if (dot > 0) originalName.substring(0, dot) else originalName
                    val ext = if (dot > 0) originalName.substring(dot) else ""
                    it.renameTo(File(dir, "${name}_$counter$ext"))
                    counter++
                }
            }
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            onFileImported(dest.absolutePath)
        } catch (_: Exception) { }
    }
    return { launcher.launch(arrayOf("audio/*")) }
}

private fun queryDisplayName(context: Context, uri: android.net.Uri): String? {
    return try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    } catch (_: Exception) { null }
}
