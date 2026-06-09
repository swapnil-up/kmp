package com.soundsentinel.ui

import com.soundsentinel.core.AudioClip
import com.soundsentinel.core.RecordingState
import com.soundsentinel.core.Session
import com.soundsentinel.core.Settings
import kotlin.uuid.Uuid

data class SoundSentinelUiState(
    val currentState: RecordingState = RecordingState.Off,
    val hasAudioPermission: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val sessions: List<Session> = emptyList(),
    val clips: List<AudioClip> = emptyList(),
    val signalLevel: Float = 0f,
    val rawLevel: Float = 0f,
    val triggerThreshold: Float = 0.01f,
    val releaseThreshold: Float = 0.004f,
    val isTriggered: Boolean = false,
    val showSettings: Boolean = false,
    val showDebug: Boolean = false,
    val settings: Settings = Settings(),
    val playingClipId: Uuid? = null,
    val isPlaying: Boolean = false,
    val playbackPosition: Long = 0,
    val playbackDuration: Long = 0,
) {
    val isServiceRunning: Boolean get() = currentState !is RecordingState.Off
}
