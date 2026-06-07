package com.soundsentinel.platform

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File

class Exporter(private val context: Context) {
    companion object {
        private const val TAG = "Exporter"
    }

    fun shareClip(clipPath: String): Boolean {
        val file = File(clipPath)
        if (!file.exists()) {
            Log.w(TAG, "shareClip: file not found: $clipPath")
            return false
        }

        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/wav"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share Recording")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Log.e(TAG, "shareClip failed", e)
            false
        }
    }

    fun shareMergedSession(clipPaths: List<String>, sessionId: String): Boolean {
        if (clipPaths.isEmpty()) {
            Log.w(TAG, "shareMergedSession: no clips")
            return false
        }

        return try {
            val mergedFile = File(context.cacheDir, "${sessionId}_merged.wav")
            if (!WavMerger.merge(clipPaths, mergedFile)) {
                Log.w(TAG, "shareMergedSession: merge failed")
                return false
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                mergedFile,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/wav"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share Merged Session")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Log.e(TAG, "shareMergedSession failed", e)
            false
        }
    }
}
