package com.soundsentinel.core

import kotlinx.datetime.Instant
import kotlin.uuid.Uuid

data class AudioClip(
    val id: Uuid,
    val sessionId: Uuid,
    val path: String,
    val format: AudioFormat,
    val sampleRate: Int,
    val channels: Int,
    val bitsPerSample: Int,
    val durationMs: Long,
    val status: ClipStatus,
    val createdAt: Instant
)

data class Session(
    val id: Uuid,
    val startTime: Instant,
    val endTime: Instant?,
    val status: SessionStatus,
    val label: String,
    val mode: SessionMode
)

enum class AudioFormat {
    WAV
}

enum class ClipStatus {
    RECORDING,
    FINALIZING,
    COMPLETED,
    RECOVERED,
    CORRUPTED
}

enum class SessionMode {
    MANUAL,
    AUTO,
    HARDWARE_SHORTCUT
}

enum class SessionStatus {
    ACTIVE,
    CLOSED,
    CRASH_RECOVERED
}
