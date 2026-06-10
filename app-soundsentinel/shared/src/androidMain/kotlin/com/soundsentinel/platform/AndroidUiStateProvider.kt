package com.soundsentinel.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

class AndroidUiStateProvider(
    private val context: Context,
    private val wavPlayer: WavPlayer,
) : UiStateProvider {

    override val hasAudioPermission: Boolean
        get() = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    override val hasNotificationPermission: Boolean
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true

    override val isPlaying: Boolean get() = wavPlayer.isPlaying
    override val playbackPosition: Long get() = wavPlayer.currentPosition
    override val playbackDuration: Long get() = wavPlayer.duration
}
