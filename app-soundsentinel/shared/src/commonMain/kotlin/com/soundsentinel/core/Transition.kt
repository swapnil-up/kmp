package com.soundsentinel.core

data class Transition(
    val newState: RecordingState,
    val effects: List<RecordingEffect>
)
