package com.stridezen.analytics

import kotlin.math.sqrt

data class AccelerometerSample(
    val x: Float,
    val y: Float,
    val z: Float,
    val timestampMs: Long
)

class CadenceEngine(
    private val windowSizeMs: Long = 3000L,
    private val minStepIntervalMs: Long = 250L,
    private val gravityAlpha: Float = 0.05f,
    private val fastAlpha: Float = 0.30f,
    private val slowAlpha: Float = 0.05f,
    private val noiseFloor: Float = 0.5f
) {
    private var gravityEst: Float = 9.81f
    private var fastEma: Float = 0f
    private var slowEma: Float = 0f
    private var prevBp: Float = 0f
    private var initialized = false
    private val stepTimestamps = mutableListOf<Long>()

    var currentSpm: Float = 0f
        private set

    fun processSample(x: Float, y: Float, z: Float, timestampMs: Long): Float {
        val magnitude = sqrt((x * x + y * y + z * z).toDouble()).toFloat()

        gravityEst += gravityAlpha * (magnitude - gravityEst)
        val hpSignal = magnitude - gravityEst

        if (!initialized) {
            fastEma = hpSignal
            slowEma = hpSignal
            prevBp = hpSignal
            initialized = true
            return 0f
        }

        fastEma += fastAlpha * (hpSignal - fastEma)
        slowEma += slowAlpha * (hpSignal - slowEma)
        val bpSignal = fastEma - slowEma

        if (prevBp < 0 && bpSignal >= 0 && kotlin.math.abs(hpSignal) > noiseFloor) {
            val lastStep = stepTimestamps.lastOrNull() ?: 0L
            if (timestampMs - lastStep >= minStepIntervalMs) {
                stepTimestamps.add(timestampMs)
            }
        }
        prevBp = bpSignal

        val cutoff = timestampMs - windowSizeMs
        stepTimestamps.removeAll { it < cutoff }

        currentSpm = calculateSpm()
        return currentSpm
    }

    fun reset() {
        gravityEst = 9.81f
        fastEma = 0f
        slowEma = 0f
        prevBp = 0f
        initialized = false
        stepTimestamps.clear()
    }

    private fun calculateSpm(): Float {
        if (stepTimestamps.size < 2) return 0f
        return (stepTimestamps.size.toFloat() / (windowSizeMs / 1000f)) * 60f
    }
}
