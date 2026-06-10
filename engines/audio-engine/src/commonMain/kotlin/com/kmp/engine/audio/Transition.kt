package com.kmp.engine.audio

sealed interface Transition {
    data class Valid(val newState: RecordingState, val effects: List<RecordingEffect>) : Transition
    data object None : Transition
}
