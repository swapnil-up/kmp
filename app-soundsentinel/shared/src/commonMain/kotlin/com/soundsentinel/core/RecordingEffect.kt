package com.soundsentinel.core

sealed interface RecordingEffect {
    data object OpenClip : RecordingEffect
    data object CloseClip : RecordingEffect
    data object FlushPreBuffer : RecordingEffect
    data object StartWriter : RecordingEffect
    data object StopWriter : RecordingEffect
    data object RecoverPending : RecordingEffect
    data object NotifyUi : RecordingEffect
    data object StartSession : RecordingEffect
    data object EndSession : RecordingEffect
}
