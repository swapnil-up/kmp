package com.soundsentinel.core

import kotlinx.datetime.Instant
import kotlin.uuid.Uuid

sealed interface RecordingEvent {
    data class StartMonitoring(val sessionId: Uuid) : RecordingEvent
    data object StopMonitoring : RecordingEvent
    data class SoundDetected(val clipId: Uuid, val timestamp: Instant) : RecordingEvent
    data class SoundLost(val timestamp: Instant) : RecordingEvent
    data object TailExpired : RecordingEvent
    data object FinalizationComplete : RecordingEvent
    data class RecoveryComplete(val sessionId: Uuid) : RecordingEvent
    data object ForceStopClip : RecordingEvent
    data class Error(val cause: Throwable) : RecordingEvent
}
