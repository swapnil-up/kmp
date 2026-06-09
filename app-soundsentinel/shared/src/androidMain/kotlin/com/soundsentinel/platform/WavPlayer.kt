package com.soundsentinel.platform

import android.media.MediaPlayer
import java.io.File

class WavPlayer {
    private var player: MediaPlayer? = null
    var currentPath: String? = null
        private set

    val isPlaying: Boolean get() = player?.isPlaying ?: false
    val currentPosition: Long get() = player?.currentPosition?.toLong() ?: 0L
    val duration: Long get() = player?.duration?.toLong() ?: 0L

    fun play(path: String) {
        stop()
        if (!File(path).exists()) return
        currentPath = path
        val mp = MediaPlayer().apply {
            setDataSource(path)
            prepare()
            start()
            setOnCompletionListener { currentPath = null }
        }
        player = mp
    }

    fun toggle() {
        val p = player ?: return
        if (p.isPlaying) {
            p.pause()
        } else if (currentPath != null) {
            p.start()
        }
    }

    fun seek(positionMs: Long) {
        player?.seekTo(positionMs.toInt())
    }

    fun stop() {
        player?.apply {
            if (isPlaying) stop()
            release()
        }
        player = null
        currentPath = null
    }
}
