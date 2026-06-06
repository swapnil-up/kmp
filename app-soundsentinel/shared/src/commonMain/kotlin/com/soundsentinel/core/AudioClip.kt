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
