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

    /**
     * Bandpass zero-crossing candidates, in order.
     *
     * Every upward crossing of the bandpass signal is a *candidate* step. The
     * candidate is only promoted to a step once the crossing rhythm looks
     * periodic — see [promoteIfRhythmic].
     */
    private val candidates = mutableListOf<Long>()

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
            candidates.add(timestampMs)
        }
        prevBp = bpSignal

        promoteIfRhythmic()

        val cutoff = timestampMs - windowSizeMs
        stepTimestamps.removeAll { it < cutoff }
        candidates.removeAll { it < cutoff }

        currentSpm = calculateSpm()
        return currentSpm
    }

    /**
     * Promotes a candidate crossing to a step only when the recent crossing
     * rhythm is consistent.
     *
     * A person walking produces bandpass crossings at a steady interval: the
     * spread between consecutive intervals is a few tens of milliseconds at
     * most. Sensor noise produces crossings too, but at irregular intervals —
     * the spread is several times the interval itself. Requiring a tight
     * rhythm is what separates the two; amplitude alone cannot, because a
     * still phone's sensor noise is the same order of magnitude as a footfall.
     *
     * The crossing that completes the rhythm is the one promoted, not the
     * current timestamp. Promoting the current timestamp instead would count
     * the same footfall once per sample that arrives after the rhythm is
     * established.
     */
    private fun promoteIfRhythmic() {
        if (candidates.size < RHYTHM_SAMPLES) return

        val intervals = ArrayList<Long>(RHYTHM_SAMPLES - 1)
        for (i in candidates.size - RHYTHM_SAMPLES + 1 until candidates.size) {
            intervals.add(candidates[i] - candidates[i - 1])
        }

        val mean = intervals.average()
        if (mean <= 0.0) return

        val variance = intervals.sumOf { (it - mean) * (it - mean) } / intervals.size
        val deviation = sqrt(variance)

        // Reject crossings whose rhythm is too irregular to be footfalls.
        if (deviation > mean * RHYTHM_TOLERANCE) return

        // Enforce a plausible cadence range for human running.
        if (mean < minStepIntervalMs) return

        val confirmed = candidates.last()
        val lastStep = stepTimestamps.lastOrNull()
        if (lastStep == null || confirmed - lastStep >= minStepIntervalMs) {
            stepTimestamps.add(confirmed)
        }
    }

    fun reset() {
        gravityEst = 9.81f
        fastEma = 0f
        slowEma = 0f
        prevBp = 0f
        initialized = false
        candidates.clear()
        stepTimestamps.clear()
    }

    private fun calculateSpm(): Float {
        if (stepTimestamps.size < 2) return 0f
        return (stepTimestamps.size.toFloat() / (windowSizeMs / 1000f)) * 60f
    }

    private companion object {
        /** Number of consecutive crossings examined when judging the rhythm. */
        const val RHYTHM_SAMPLES = 4

        /**
         * Maximum interval spread, as a fraction of the mean interval, for the
         * rhythm to count as periodic.
         */
        const val RHYTHM_TOLERANCE = 0.25
    }
}
