package com.kmp.engine.audio

import com.kmp.engine.audio.audio.CircularAudioBuffer
import com.kmp.engine.audio.audio.SignalAnalyzer
import com.kmp.engine.audio.audio.TriggerDetector
import kotlin.concurrent.Volatile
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
            dispatch(RecordingEvent.SoundDetected(Uuid.random(), Instant.fromEpochMilliseconds(nowMs)))
        } else if (wasTriggered && !detector.isTriggered) {
            dispatch(RecordingEvent.SoundLost(Instant.fromEpochMilliseconds(nowMs)))
        } else {
            emptyList()
        }

        val tailEffects = if (state is RecordingState.Trailing) {
            val silentSince = (state as RecordingState.Trailing).silenceStarted.toEpochMilliseconds()
            if (nowMs - silentSince >= settings.tailTimeoutMs) {
                dispatch(RecordingEvent.TailExpired)
            } else emptyList()
        } else emptyList()

        val finalizeEffects = if (state is RecordingState.Finalizing) {
            dispatch(RecordingEvent.FinalizationComplete)
        } else emptyList()

        return soundEffects + tailEffects + finalizeEffects
    }

    fun forceStopClip(): List<RecordingEffect> = dispatch(RecordingEvent.ForceStopClip)

    fun error(cause: Throwable = RuntimeException("engine error")): List<RecordingEffect> =
        dispatch(RecordingEvent.Error(cause))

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
        const val DEFAULT_ANALYSIS_WINDOW = SAMPLE_RATE / (1000 / ANALYSIS_INTERVAL_MS.toInt())
        const val DEFAULT_BUFFER_CAPACITY = SAMPLE_RATE * 7
        const val DEFAULT_TAIL_TIMEOUT_MS = 5000L
        const val DEFAULT_TRIGGER_THRESHOLD = 0.01f
        const val DEFAULT_RELEASE_THRESHOLD = 0.004f
        const val DEFAULT_HOLD_FRAMES = 20
    }
}
