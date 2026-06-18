package com.stridezen.presentation

enum class SessionPhase { IDLE, TRACKING, PAUSED, SUMMARY }

data class TrackedRunUiState(
    val currentSpm: Int = 0,
    val targetSpm: Int = 180,
    val isBelowTarget: Boolean = false,
    val elapsedSeconds: Long = 0,
    val averageCadence: Float = 0f,
    val currentPhase: SessionPhase = SessionPhase.IDLE,
    val sampleCount: Long = 0,
    val currentMagnitude: Float = 0f
)
