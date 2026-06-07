package com.soundsentinel.core

sealed interface Transition {
    data class Valid(val newState: RecordingState, val effects: List<RecordingEffect>) : Transition
    data object None : Transition
}
