package com.localscribe.transcription

data class TranscribeResult(
    val text: String,
    val durationMs: Long,
)

interface TranscriptionEngine {
    suspend fun transcribe(
        audioPath: String,
        modelPath: String,
        onProgress: (Float) -> Unit,
    ): TranscribeResult

    fun cancel()
}
