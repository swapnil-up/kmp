package com.soundsentinel.core.audio

import kotlin.math.sqrt

object SignalAnalyzer {
    fun level(samples: ShortArray): Float {
        if (samples.isEmpty()) return 0.0f
        var sumSquares = 0.0f
        for (s in samples) {
            val normalized = s.toFloat() / 32767.0f
            sumSquares += normalized * normalized
        }
        return sqrt(sumSquares / samples.size)
    }
}
