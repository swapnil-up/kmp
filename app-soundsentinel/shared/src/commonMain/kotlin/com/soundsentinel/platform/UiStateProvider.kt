package com.soundsentinel.platform

interface UiStateProvider {
    val hasAudioPermission: Boolean
    val hasNotificationPermission: Boolean
    val isPlaying: Boolean
    val playbackPosition: Long
    val playbackDuration: Long
}
