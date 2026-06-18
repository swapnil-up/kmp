package com.stridezen.analytics

import kotlin.math.sqrt
import com.kmp.platform.currentTimeMillis

data class AccelerometerSample(
    val x: Float,
    val y: Float,
    val z: Float,
    val timestampMs: Long
)

class CadenceEngine(
    private val windowSizeMs: Long = 3000L,
    private val minStepIntervalMs: Long = 250L,
    private val alpha: Float = 0.35f,
    private val thresholdMultiplier: Float = 2.5f,
    private val statsWindowSize: Int = 50
) {
    private var lastFiltered: Float = 0f
    private val statsBuffer = FloatArray(statsWindowSize)
    private var statsIndex = 0
    private var statsCount = 0
    private val stepTimestamps = mutableListOf<Long>()
    private var aboveThreshold = false

    var currentSpm: Float = 0f
        private set

    fun processSample(x: Float, y: Float, z: Float, timestampMs: Long): Float {
        val rawMagnitude = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
        val filtered = lastFiltered + alpha * (rawMagnitude - lastFiltered)
        lastFiltered = filtered

        statsBuffer[statsIndex] = filtered
        statsIndex = (statsIndex + 1) % statsWindowSize
        if (statsCount < statsWindowSize) statsCount++

        val mean = statsBuffer.take(statsCount).average().toFloat()
        val variance = statsBuffer.take(statsCount)
            .map { (it - mean) * (it - mean) }
            .average()
            .toFloat()
        val std = sqrt(variance.toDouble()).toFloat()
        val threshold = mean + thresholdMultiplier * std

        if (filtered > threshold && !aboveThreshold) {
            aboveThreshold = true
            val lastStep = stepTimestamps.lastOrNull() ?: 0L
            if (timestampMs - lastStep >= minStepIntervalMs) {
                stepTimestamps.add(timestampMs)
            }
        } else if (filtered <= threshold) {
            aboveThreshold = false
        }

        val cutoff = timestampMs - windowSizeMs
        stepTimestamps.removeAll { it < cutoff }

        currentSpm = calculateSpm()
        return currentSpm
    }

    fun reset() {
        lastFiltered = 0f
        statsBuffer.fill(0f)
        statsIndex = 0
        statsCount = 0
        stepTimestamps.clear()
        aboveThreshold = false
    }

    private fun calculateSpm(): Float {
        if (stepTimestamps.size < 2) return 0f
        return (stepTimestamps.size.toFloat() / (windowSizeMs / 1000f)) * 60f
    }
}
