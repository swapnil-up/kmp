package com.localscribe.transcription

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WhisperEngine(
    private val audioDecoder: AudioDecoder,
    private val whisperNative: WhisperNative,
) : TranscriptionEngine {

    override suspend fun transcribe(
        audioPath: String,
        modelPath: String,
        onProgress: (Float) -> Unit,
    ): TranscribeResult = withContext(Dispatchers.Default) {
        onProgress(0.0f)
        val ctx = whisperNative.initContext(modelPath)
        onProgress(0.15f)

        try {
            val samples = audioDecoder.decodeToFloats(audioPath)
            onProgress(0.35f)

            val startTime = System.currentTimeMillis()
            whisperNative.fullTranscribe(ctx, samples) { whisperProgress ->
                onProgress(0.35f + 0.50f * (whisperProgress / 100f))
            }
            val durationMs = System.currentTimeMillis() - startTime
            onProgress(0.85f)

            val nSegments = whisperNative.getTextSegmentCount(ctx)
            val text = buildString {
                for (i in 0 until nSegments) {
                    append(whisperNative.getTextSegment(ctx, i))
                }
            }
            onProgress(1.0f)

            TranscribeResult(text = text.trim(), durationMs = durationMs)
        } finally {
            whisperNative.freeContext(ctx)
        }
    }

    override fun cancel() {
        whisperNative.cancelTranscribe()
    }
}
