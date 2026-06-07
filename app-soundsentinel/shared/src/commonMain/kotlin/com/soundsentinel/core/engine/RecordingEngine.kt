package com.soundsentinel.core.engine

import com.soundsentinel.core.RecordingEffect
import com.soundsentinel.core.RecordingEvent
import com.soundsentinel.core.RecordingEvent.SoundDetected
import com.soundsentinel.core.RecordingEvent.SoundLost
import com.soundsentinel.core.RecordingEvent.TailExpired
import com.soundsentinel.core.RecordingEvent.FinalizationComplete
import com.soundsentinel.core.RecordingEvent.Error
import com.soundsentinel.core.RecordingState
import com.soundsentinel.core.Settings
import com.soundsentinel.core.Transition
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
        holdFrames = DEFAULT_HOLD_FRAMES,
    ),
    val analysisWindow: Int = DEFAULT_ANALYSIS_WINDOW,
) {
    @Volatile
    private var state: RecordingState = RecordingState.Off
    private var _sessionId: Uuid? = null

    @Volatile
    var rawLevel: Float = 0f
        private set

    var settings: Settings = Settings().validate()
        private set

    val currentState: RecordingState get() = state
    val sessionId: Uuid? get() = _sessionId

    fun updateSettings(newSettings: Settings) {
        val validated = newSettings.validate()
        settings = validated
        detector.updateThresholds(validated.triggerThreshold, validated.releaseThreshold)
    }

    fun start(sessionId: Uuid): List<RecordingEffect> {
        _sessionId = sessionId
        return dispatch(RecordingEvent.StartMonitoring(sessionId))
    }

    fun stop(): List<RecordingEffect> = dispatch(RecordingEvent.StopMonitoring)

    fun processFrame(frame: ShortArray, nowMs: Long): List<RecordingEffect> {
        buffer.write(frame)
        val level = SignalAnalyzer.level(frame)
        rawLevel = level
        val wasTriggered = detector.isTriggered
        detector.process(level)

        val soundEffects = if (!wasTriggered && detector.isTriggered) {
            dispatch(SoundDetected(Uuid.random(), Instant.fromEpochMilliseconds(nowMs)))
        } else if (wasTriggered && !detector.isTriggered) {
            dispatch(SoundLost(Instant.fromEpochMilliseconds(nowMs)))
        } else {
            emptyList()
        }

        val tailEffects = if (state is RecordingState.Trailing) {
            val silentSince = (state as RecordingState.Trailing).silenceStarted.toEpochMilliseconds()
            if (nowMs - silentSince >= settings.tailTimeoutMs) {
                dispatch(TailExpired)
            } else emptyList()
        } else emptyList()

        val finalizeEffects = if (state is RecordingState.Finalizing) {
            dispatch(FinalizationComplete)
        } else emptyList()

        return soundEffects + tailEffects + finalizeEffects
    }

    fun forceStopClip(): List<RecordingEffect> = dispatch(RecordingEvent.ForceStopClip)

    fun error(cause: Throwable = RuntimeException("engine error")): List<RecordingEffect> =
        dispatch(Error(cause))

    fun reset() {
        buffer.clear()
        detector.reset()
        state = RecordingState.Off
        _sessionId = null
    }

    private fun dispatch(event: RecordingEvent): List<RecordingEffect> {
        return when (val t = RecordingStateMachine.reduce(state, event)) {
            is Transition.Valid -> {
                state = t.newState
                t.effects
            }
            is Transition.None -> emptyList()
        }
    }

    companion object {
        const val SAMPLE_RATE = 16000
        const val ANALYSIS_INTERVAL_MS = 100L
        const val DEFAULT_ANALYSIS_WINDOW = SAMPLE_RATE / (1000 / ANALYSIS_INTERVAL_MS.toInt()) // 1600 samples
        const val DEFAULT_BUFFER_CAPACITY = SAMPLE_RATE * 7 // 7-second prebuffer
        const val DEFAULT_TAIL_TIMEOUT_MS = 5000L
        const val DEFAULT_TRIGGER_THRESHOLD = 0.01f
        const val DEFAULT_RELEASE_THRESHOLD = 0.004f
        const val DEFAULT_HOLD_FRAMES = 20
    }
}
