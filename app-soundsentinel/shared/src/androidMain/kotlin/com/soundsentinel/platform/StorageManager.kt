package com.soundsentinel.platform

import android.content.Context
import android.util.Log
import com.soundsentinel.data.repository.AudioClipRepository
import java.io.File

class StorageManager(
    private val context: Context,
    private val audioClipRepository: AudioClipRepository,
) {
    companion object {
        private const val TAG = "StorageManager"
    }

    data class StorageStats(
        val totalBytes: Long,
        val clipCount: Int,
    )

    suspend fun getStats(): StorageStats {
        val clipsDir = getClipsDir()
        val files = clipsDir.listFiles()?.filter { it.isFile && it.name.endsWith(".wav") } ?: emptyList()
        return StorageStats(
            totalBytes = files.sumOf { it.length() },
            clipCount = files.size,
        )
    }

    suspend fun cleanup(storageLimitMb: Int, retentionDays: Int) {
        val now = System.currentTimeMillis()
        val retentionMs = retentionDays * 24L * 60 * 60 * 1000
        val cutoff = now - retentionMs

        val clips = audioClipRepository.getAll().toMutableList()
        val dbPaths = clips.map { it.path }.toSet()

        // 1. Retention policy: delete clips older than retentionDays
        val expired = clips.filter { it.createdAt.toEpochMilliseconds() < cutoff }
        for (clip in expired) {
            audioClipRepository.deleteById(clip.id)
            File(clip.path).delete()
            Log.i(TAG, "Deleted expired clip: ${clip.id}")
        }
        clips.removeAll(expired.toSet())

        // 2. Storage cap: delete oldest until under limit
        val limitBytes = storageLimitMb * 1024L * 1024L
        var totalSize = clips.sumOf { File(it.path).length() }
        val sorted = clips.sortedBy { it.createdAt }
        for (clip in sorted) {
            if (totalSize <= limitBytes) break
            val file = File(clip.path)
            totalSize -= file.length()
            audioClipRepository.deleteById(clip.id)
            file.delete()
            Log.i(TAG, "Deleted clip for storage cap: ${clip.id}")
        }

        // 3. Orphan files: files without DB entries
        val clipsDir = getClipsDir()
        clipsDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.endsWith(".wav") && file.absolutePath !in dbPaths) {
                file.delete()
                Log.i(TAG, "Deleted orphan file: ${file.name}")
            }
        }
    }

    private fun getClipsDir(): File {
        return File(context.filesDir, "clips").apply { mkdirs() }
    }
}