package com.localscribe

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import java.io.File

class MainActivity : ComponentActivity() {

    private val pendingFilePath: MutableState<String?> = mutableStateOf(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        handleIntent(intent)

        setContent {
            App(pendingFilePath = pendingFilePath)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("audio/") == true) {
            val uri: Uri? = intent.getParcelableExtra(Intent.EXTRA_STREAM)
            val localPath = uri?.let { copyToLocal(it) }
            if (localPath != null) {
                pendingFilePath.value = localPath
            }
        }
    }

    private fun copyToLocal(uri: Uri): String? {
        return try {
            val ext = when {
                uri.toString().endsWith(".wav", true) -> ".wav"
                uri.toString().endsWith(".mp3", true) -> ".mp3"
                uri.toString().endsWith(".ogg", true) -> ".ogg"
                else -> ".m4a"
            }
            val filename = "shared_${System.currentTimeMillis()}$ext"
            val dir = File(filesDir, "recordings").also { it.mkdirs() }
            val dest = File(dir, filename)
            contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            dest.absolutePath
        } catch (e: Exception) {
            Log.e("MainActivity", "Failed to copy shared audio", e)
            null
        }
    }
}
