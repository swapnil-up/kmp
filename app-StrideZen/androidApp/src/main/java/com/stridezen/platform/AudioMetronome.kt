package com.stridezen.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.kmp.platform.AndroidContext

class AndroidAudioMetronome : com.stridezen.platform.AudioMetronome {

    private val context: Context = AndroidContext.appContext!!
    private val soundPool: SoundPool
    private var soundId: Int = -1
    private var streamId: Int = -1
    private var currentVolume: Float = 0f

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(1)
            .setAudioAttributes(attrs)
            .build()
        soundId = soundPool.load(
            context,
            context.resources.getIdentifier("tick", "raw", context.packageName),
            1
        )
    }

    override fun start() {
        streamId = soundPool.play(soundId, currentVolume, currentVolume, 1, 0, 1f)
    }

    override fun setVolume(level: Float) {
        currentVolume = level.coerceIn(0f, 1f)
        if (streamId != -1) {
            soundPool.setVolume(streamId, currentVolume, currentVolume)
        }
    }

    override fun stop() {
        if (streamId != -1) {
            soundPool.stop(streamId)
            streamId = -1
        }
    }

    fun release() {
        stop()
        soundPool.release()
    }
}
