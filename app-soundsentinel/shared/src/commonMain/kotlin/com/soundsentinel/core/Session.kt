package com.soundsentinel.core

import kotlinx.datetime.Instant
import kotlin.uuid.Uuid

data class Session(
    val id: Uuid,
    val startTime: Instant,
    val endTime: Instant?,
    val status: SessionStatus,
    val label: String,
    val mode: SessionMode
)
