package com.soundsentinel.core

import kotlinx.datetime.Instant
import kotlin.uuid.Uuid

sealed interface RecordingState {
    data object Off : RecordingState

    data class Monitoring(
        val sessionId: Uuid
    ) : RecordingState

    data class Recording(
        val sessionId: Uuid,
        val clipId: Uuid,
        val startedAt: Instant
    ) : RecordingState

    data class Trailing(
        val sessionId: Uuid,
        val clipId: Uuid,
        val silenceStarted: Instant
    ) : RecordingState

    data class Finalizing(
        val sessionId: Uuid,
        val clipId: Uuid
    ) : RecordingState
}
