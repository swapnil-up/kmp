package com.localscribe.transcription

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WhisperEngine(
    private val audioDecoder: AudioDecoder,
) : TranscriptionEngine {

    override suspend fun transcribe(
        audioPath: String,
        modelPath: String,
        onProgress: (Float) -> Unit,
    ): TranscribeResult = withContext(Dispatchers.Default) {
        onProgress(0.0f)
        val ctx = WhisperNative.initContext(modelPath)
        onProgress(0.15f)

        try {
            val samples = audioDecoder.decodeToFloats(audioPath)
            onProgress(0.35f)

            val startTime = System.currentTimeMillis()
            WhisperNative.fullTranscribe(ctx, samples)
            val durationMs = System.currentTimeMillis() - startTime
            onProgress(0.85f)

            val nSegments = WhisperNative.getTextSegmentCount(ctx)
            val text = buildString {
                for (i in 0 until nSegments) {
                    append(WhisperNative.getTextSegment(ctx, i))
                }
            }
            onProgress(1.0f)

            TranscribeResult(text = text.trim(), durationMs = durationMs)
        } finally {
            WhisperNative.freeContext(ctx)
        }
    }

    override fun cancel() {
    }
}
