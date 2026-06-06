package com.soundsentinel.core.engine

import com.soundsentinel.core.RecordingEffect
import com.soundsentinel.core.RecordingEvent
import com.soundsentinel.core.RecordingEvent.SoundDetected
import com.soundsentinel.core.RecordingEvent.SoundLost
import com.soundsentinel.core.RecordingEvent.TailExpired
import com.soundsentinel.core.RecordingEvent.FinalizationComplete
import com.soundsentinel.core.RecordingEvent.Error
import com.soundsentinel.core.RecordingState
import com.soundsentinel.core.audio.CircularAudioBuffer
import com.soundsentinel.core.audio.SignalAnalyzer
import com.soundsentinel.core.audio.TriggerDetector
import com.soundsentinel.core.state.RecordingStateMachine
import kotlinx.datetime.Instant
import kotlin.uuid.Uuid

class RecordingEngine(
    val buffer: CircularAudioBuffer = CircularAudioBuffer(DEFAULT_BUFFER_CAPACITY),
    val detector: TriggerDetector = TriggerDetector(
        triggerThreshold = DEFAULT_TRIGGER_THRESHOLD,
        releaseThreshold = DEFAULT_RELEASE_THRESHOLD,
    ),
    val analysisWindow: Int = DEFAULT_ANALYSIS_WINDOW,
    private val tailTimeoutMs: Long = DEFAULT_TAIL_TIMEOUT_MS,
) {
    @Volatile
    private var state: RecordingState = RecordingState.Off
    private var _sessionId: Uuid? = null

    val currentState: RecordingState get() = state
    val sessionId: Uuid? get() = _sessionId

    fun start(sessionId: Uuid): List<RecordingEffect> {
        _sessionId = sessionId
        return dispatch(RecordingEvent.StartMonitoring(sessionId))
    }

    fun stop(): List<RecordingEffect> = dispatch(RecordingEvent.StopMonitoring)

    fun processFrame(frame: ShortArray, nowMs: Long): List<RecordingEffect> {
        buffer.write(frame)
        val level = SignalAnalyzer.level(frame)
        val wasTriggered = detector.isTriggered
        detector.process(level)

        val effects = mutableListOf<RecordingEffect>()

        if (!wasTriggered && detector.isTriggered) {
            effects.addAll(dispatch(SoundDetected(Uuid.random(), Instant.fromEpochMilliseconds(nowMs))))
        } else if (wasTriggered && !detector.isTriggered) {
            effects.addAll(dispatch(SoundLost(Instant.fromEpochMilliseconds(nowMs))))
        }

        if (state is RecordingState.Trailing) {
            val silentSince = (state as RecordingState.Trailing).silenceStarted.toEpochMilliseconds()
            if (nowMs - silentSince >= tailTimeoutMs) {
                effects.addAll(dispatch(TailExpired))
            }
        }

        if (state is RecordingState.Finalizing) {
            effects.addAll(dispatch(FinalizationComplete))
        }

        return effects
    }

    fun error(cause: Throwable = RuntimeException("engine error")): List<RecordingEffect> =
        dispatch(Error(cause))

    fun reset() {
        buffer.clear()
        detector.reset()
        state = RecordingState.Off
        _sessionId = null
    }

    private fun dispatch(event: RecordingEvent): List<RecordingEffect> {
        val transition = RecordingStateMachine.reduce(state, event)
        state = transition.newState
        return transition.effects
    }

    companion object {
        const val SAMPLE_RATE = 16000
        const val ANALYSIS_INTERVAL_MS = 100L
        const val DEFAULT_ANALYSIS_WINDOW = SAMPLE_RATE / (1000 / ANALYSIS_INTERVAL_MS.toInt()) // 1600 samples
        const val DEFAULT_BUFFER_CAPACITY = SAMPLE_RATE * 7 // 7-second prebuffer
        const val DEFAULT_TAIL_TIMEOUT_MS = 5000L
        const val DEFAULT_TRIGGER_THRESHOLD = 0.05f
        const val DEFAULT_RELEASE_THRESHOLD = 0.02f
    }
}
