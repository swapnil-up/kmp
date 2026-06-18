package com.stridezen.domain

import com.kmp.platform.currentTimeMillis

sealed class RunningSession {

    abstract val targetCadence: Float

    data object Idle : RunningSession() {
        override val targetCadence: Float get() = 180f
    }

    data class Tracking(
        val startTimeMs: Long,
        override val targetCadence: Float,
        val currentCadence: Float = 0f,
        val totalElapsedPausedMs: Long = 0,
        val isBelowTarget: Boolean = false
    ) : RunningSession()

    data class Paused(
        val startTimeMs: Long,
        val pauseStartMs: Long,
        val totalElapsedPausedMs: Long,
        override val targetCadence: Float,
        val currentCadence: Float = 0f
    ) : RunningSession()

    data class Summary(
        val totalTimeMs: Long,
        override val targetCadence: Float,
        val averageCadence: Float = 0f,
        val cadenceReadings: List<Float> = emptyList()
    ) : RunningSession()
}

class SessionManager {

    var state: RunningSession = RunningSession.Idle
        private set

    private val cadenceHistory = mutableListOf<Float>()
    private var cadenceBelowStartMs: Long? = null

    fun start(targetCadence: Float) {
        cadenceHistory.clear()
        cadenceBelowStartMs = null
        state = RunningSession.Tracking(
            startTimeMs = currentTimeMillis(),
            targetCadence = targetCadence
        )
    }

    fun pause() {
        val tracking = state as? RunningSession.Tracking ?: return
        state = RunningSession.Paused(
            startTimeMs = tracking.startTimeMs,
            pauseStartMs = currentTimeMillis(),
            totalElapsedPausedMs = tracking.totalElapsedPausedMs,
            targetCadence = tracking.targetCadence,
            currentCadence = tracking.currentCadence
        )
    }

    fun resume() {
        val paused = state as? RunningSession.Paused ?: return
        val pauseDuration = currentTimeMillis() - paused.pauseStartMs
        state = RunningSession.Tracking(
            startTimeMs = paused.startTimeMs,
            targetCadence = paused.targetCadence,
            currentCadence = paused.currentCadence,
            totalElapsedPausedMs = paused.totalElapsedPausedMs + pauseDuration
        )
    }

    fun stop() {
        val elapsedMs: Long
        val targetCadence: Float
        when (val s = state) {
            is RunningSession.Tracking -> {
                elapsedMs = currentTimeMillis() - s.startTimeMs - s.totalElapsedPausedMs
                targetCadence = s.targetCadence
            }
            is RunningSession.Paused -> {
                elapsedMs = s.pauseStartMs - s.startTimeMs - s.totalElapsedPausedMs
                targetCadence = s.targetCadence
            }
            else -> return
        }
        val avgCadence = if (cadenceHistory.isNotEmpty()) {
            cadenceHistory.average().toFloat()
        } else 0f
        state = RunningSession.Summary(
            totalTimeMs = elapsedMs,
            targetCadence = targetCadence,
            averageCadence = avgCadence,
            cadenceReadings = cadenceHistory.toList()
        )
    }

    fun discard() {
        cadenceHistory.clear()
        cadenceBelowStartMs = null
        state = RunningSession.Idle
    }

    fun updateCadence(spm: Float) {
        val tracking = state as? RunningSession.Tracking ?: return
        cadenceHistory.add(spm)

        val isBelow = spm > 0f && spm < tracking.targetCadence

        if (isBelow) {
            val belowStart = cadenceBelowStartMs ?: currentTimeMillis()
            cadenceBelowStartMs = belowStart
            val sustainedBelow = (currentTimeMillis() - belowStart) >= 2000L
            state = tracking.copy(currentCadence = spm, isBelowTarget = sustainedBelow)
        } else {
            cadenceBelowStartMs = null
            state = tracking.copy(currentCadence = spm, isBelowTarget = false)
        }
    }

    fun elapsedMs(): Long {
        return when (val s = state) {
            is RunningSession.Tracking ->
                currentTimeMillis() - s.startTimeMs - s.totalElapsedPausedMs
            is RunningSession.Paused ->
                s.pauseStartMs - s.startTimeMs - s.totalElapsedPausedMs
            else -> 0L
        }
    }
}
