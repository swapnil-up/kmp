package com.soundsentinel.platform

import android.util.Log
import com.soundsentinel.core.AudioClip
import com.soundsentinel.core.ClipStatus
import com.soundsentinel.core.audio.WavRecovery
import com.soundsentinel.data.repository.AudioClipRepository
import com.soundsentinel.data.repository.RecoveryLogRepository
import kotlin.uuid.Uuid
import java.io.File

class RecoveryManager(
    private val audioClipRepository: AudioClipRepository,
    private val recoveryLogRepository: RecoveryLogRepository,
) {
    suspend fun recoverPendingClips(): RecoverySummary {
        val pending = audioClipRepository.getPending()
        if (pending.isEmpty()) return RecoverySummary(0, 0, 0)

        Log.i(TAG, "recoverPendingClips: ${pending.size} pending clip(s)")

        var recovered = 0
        var corrupted = 0

        for (clip in pending) {
            val result = recoverClip(clip)
            if (result.success) recovered++ else corrupted++
            Log.i(TAG, "recoverPendingClips: clip=${clip.id} success=${result.success} msg=${result.message}")
        }

        Log.i(TAG, "recoverPendingClips: done — $recovered recovered, $corrupted corrupted")
        return RecoverySummary(pending.size, recovered, corrupted)
    }

    private suspend fun recoverClip(clip: AudioClip): RecoveryResult {
        return try {
            val file = File(clip.path)
            if (!file.exists()) {
                audioClipRepository.updateStatus(clip.id, ClipStatus.CORRUPTED)
                recoveryLogRepository.log(clip.id, "FILE_NOT_FOUND: ${clip.path}")
                RecoveryResult(clip.id, false, "file not found")
            } else if (!file.isFile) {
                audioClipRepository.updateStatus(clip.id, ClipStatus.CORRUPTED)
                recoveryLogRepository.log(clip.id, "NOT_A_FILE: ${clip.path}")
                RecoveryResult(clip.id, false, "not a file")
            } else {
                val fileLength = file.length().toInt()
                if (fileLength <= WavRecovery.HEADER_SIZE) {
                    audioClipRepository.updateStatus(clip.id, ClipStatus.CORRUPTED)
                    recoveryLogRepository.log(clip.id, "FILE_TOO_SMALL: ${fileLength}B")
                    file.delete()
                    RecoveryResult(clip.id, false, "file too small, deleted")
                } else {
                    val bytes = file.readBytes()
                    val result = WavRecovery.recover(bytes)

                    val correctedHeader = WavRecovery.createHeader(result.actualDataSize)
                    file.writeBytes(correctedHeader + result.audioData)

                    val durationMs = (result.actualDataSize.toLong() * 1000L) / 32000L

                    audioClipRepository.complete(clip.id, durationMs, ClipStatus.RECOVERED)
                    recoveryLogRepository.log(
                        clip.id,
                        "RECOVERED size=${result.actualDataSize} corrupted=${result.isCorrupted}",
                    )
                    RecoveryResult(clip.id, true, "recovered")
                }
            }
        } catch (e: Exception) {
            audioClipRepository.updateStatus(clip.id, ClipStatus.CORRUPTED)
            recoveryLogRepository.log(clip.id, "RECOVERY_FAILED: ${e.message.orEmpty()}")
            RecoveryResult(clip.id, false, "exception: ${e.message}")
        }
    }

    data class RecoverySummary(
        val totalPending: Int,
        val recovered: Int,
        val corrupted: Int,
    )

    data class RecoveryResult(
        val clipId: Uuid,
        val success: Boolean,
        val message: String,
    )

    companion object {
        private const val TAG = "RecoveryManager"
    }
}
