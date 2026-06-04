package com.localscribe.features.recording

enum class RecordingStatus {
    Idle,
    Recording,
    Paused,
    Stopped,
}

data class RecordingUiState(
    val status: RecordingStatus = RecordingStatus.Idle,
    val elapsedTimeMs: Long = 0L,
    val filePath: String? = null,
    val error: String? = null,
)
