package com.soundsentinel.core.engine

import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

object TestAudio {
    const val SAMPLE_RATE = 16000
    const val FRAME_SIZE = SAMPLE_RATE / 10 // 100ms

    fun silence(size: Int = FRAME_SIZE): ShortArray = ShortArray(size)

    fun level(rms: Float, size: Int = FRAME_SIZE, freq: Float = 440f): ShortArray {
        val amplitude = (rms * 32767.0 * sqrt(2.0)).toInt().coerceIn(0, 32767)
        return ShortArray(size) { i ->
            val value = (amplitude * sin(2.0 * PI * freq * i / SAMPLE_RATE)).toInt()
            value.coerceIn(-32768, 32767).toShort()
        }
    }

    fun triggerLevel(size: Int = FRAME_SIZE): ShortArray = level(0.5f, size)
    fun ambientLevel(size: Int = FRAME_SIZE): ShortArray = level(0.05f, size)
}
