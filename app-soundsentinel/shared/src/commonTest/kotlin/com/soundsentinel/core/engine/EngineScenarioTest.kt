package com.soundsentinel.core.engine

import com.soundsentinel.core.RecordingEffect
import com.soundsentinel.core.RecordingState
import com.soundsentinel.core.Settings
import com.soundsentinel.core.audio.TriggerDetector
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class EngineScenarioTest {

    private val sessionId = Uuid.random()

    private fun createEngine(
        tailTimeoutMs: Long = RecordingEngine.DEFAULT_TAIL_TIMEOUT_MS,
        triggerThreshold: Float = 0.3f,
        releaseThreshold: Float = 0.15f,
    ): RecordingEngine {
        val engine = RecordingEngine(
            detector = TriggerDetector(triggerThreshold, releaseThreshold, smoothingWindow = 1),
        )
        engine.updateSettings(Settings(
            triggerThreshold = triggerThreshold,
            releaseThreshold = releaseThreshold,
            tailTimeoutMs = tailTimeoutMs,
        ))
        return engine
    }

    @Test
    fun `full lifecycle silence-trigger-trail-finalize-monitoring`() {
        val engine = createEngine(tailTimeoutMs = 100L)
        engine.start(sessionId)
        val loop = SimulatedAudioLoop(engine)
        val result = loop.run(Scenarios.silenceThenTrigger(
            silenceDurationMs = 500,
            speechDurationMs = 300,
            tailTimeoutMs = 100,
        ))

        assertTrue(engine.currentState is RecordingState.Monitoring, "Should end in Monitoring: ${engine.currentState}")

        val allEffects = result.totalEffects
        assertEquals(
            listOf(
                RecordingEffect.OpenClip,
                RecordingEffect.StartWriter,
                RecordingEffect.FlushPreBuffer,
                RecordingEffect.CloseClip,
                RecordingEffect.StopWriter,
                RecordingEffect.NotifyUi,
            ),
            allEffects,
            "Effects should be exactly: OpenClip, StartWriter, FlushPreBuffer, CloseClip, StopWriter, NotifyUi",
        )
    }

    @Test
    fun `no effects during silent monitoring`() {
        val engine = createEngine()
        engine.start(sessionId)
        val loop = SimulatedAudioLoop(engine)
        val result = loop.run(Scenarios.silenceThenTrigger(
            silenceDurationMs = 3000,
            speechDurationMs = 0,
            tailTimeoutMs = 100,
        ))

        assertTrue(result.totalEffects.isEmpty(), "Silent monitoring should produce no effects")
        assertTrue(engine.currentState is RecordingState.Monitoring, "Should remain in Monitoring")
    }

    @Test
    fun `mid-level ambient does not trigger`() {
        val engine = createEngine(
            triggerThreshold = 0.3f,
            releaseThreshold = 0.15f,
        )
        engine.start(sessionId)
        val loop = SimulatedAudioLoop(engine)
        val result = loop.run(Scenarios.midLevelOnly())

        assertTrue(result.totalEffects.isEmpty(), "Mid-level ambient (rms=0.2) should not trigger at threshold 0.3")
        assertTrue(engine.currentState is RecordingState.Monitoring, "Should remain in Monitoring")
    }

    @Test
    fun `engine maintains deterministic output for identical inputs`() {
        val run1 = runFullCycle()
        val run2 = runFullCycle()

        assertEquals(run1.totalEffects.size, run2.totalEffects.size, "Effect counts should match")
        assertEquals(run1.totalEffects, run2.totalEffects, "Effect lists should be identical")
        assertEquals(run1.finalState::class, run2.finalState::class, "Final state types should match")
    }

    private fun runFullCycle(): SimulatedAudioLoop.ScenarioResult {
        val engine = createEngine(tailTimeoutMs = 100L)
        engine.start(Uuid.random())
        val loop = SimulatedAudioLoop(engine)
        return loop.run(Scenarios.silenceThenTrigger(
            silenceDurationMs = 500,
            speechDurationMs = 300,
            tailTimeoutMs = 100,
        ))
    }

    @Test
    fun `bursts within tail window use same clip`() {
        val engine = createEngine(tailTimeoutMs = 500L)
        engine.start(sessionId)
        val loop = SimulatedAudioLoop(engine)
        val result = loop.run(Scenarios.burstPattern(tailTimeoutMs = 500L))

        val allEffects = result.totalEffects
        val openCount = allEffects.count { it == RecordingEffect.OpenClip }
        val closeCount = allEffects.count { it == RecordingEffect.CloseClip }

        assertEquals(1, openCount, "Re-trigger during trailing should re-use existing clip, got $openCount")
        assertEquals(1, closeCount, "Only the final tail expiry closes a clip, got $closeCount")
    }

    @Test
    fun `rapid toggling does not cause illegal state transitions`() {
        val engine = createEngine(tailTimeoutMs = 100L)
        engine.start(sessionId)
        val loop = SimulatedAudioLoop(engine)
        val result = loop.run(Scenarios.rapidToggling())

        for ((i, state) in result.stateHistory.withIndex()) {
            assertTrue(
                state is RecordingState.Monitoring ||
                    state is RecordingState.Recording ||
                    state is RecordingState.Trailing ||
                    state is RecordingState.Finalizing,
                "Illegal state $state at frame $i",
            )
        }
    }

    @Test
    fun `effect ordering invariants hold`() {
        val engine = createEngine(tailTimeoutMs = 100L)
        engine.start(sessionId)
        val loop = SimulatedAudioLoop(engine)
        val result = loop.run(Scenarios.silenceThenTrigger(
            silenceDurationMs = 500,
            speechDurationMs = 300,
            tailTimeoutMs = 100,
        ))

        val allEffects = result.totalEffects
        val openIdx = allEffects.indexOf(RecordingEffect.OpenClip)
        val closeIdx = allEffects.indexOf(RecordingEffect.CloseClip)
        val startWriterIdx = allEffects.indexOf(RecordingEffect.StartWriter)
        val stopWriterIdx = allEffects.indexOf(RecordingEffect.StopWriter)
        val flushIdx = allEffects.indexOf(RecordingEffect.FlushPreBuffer)

        assertTrue(openIdx >= 0, "OpenClip should be present")
        assertTrue(closeIdx >= 0, "CloseClip should be present")
        assertTrue(openIdx < closeIdx, "OpenClip ($openIdx) should come before CloseClip ($closeIdx)")
        assertTrue(startWriterIdx < flushIdx,
            "StartWriter ($startWriterIdx) should come before FlushPreBuffer ($flushIdx)")
        assertTrue(startWriterIdx < stopWriterIdx,
            "StartWriter ($startWriterIdx) should come before StopWriter ($stopWriterIdx)")
    }

    @Test
    fun `re-trigger during trailing resumes recording`() {
        val engine = createEngine(tailTimeoutMs = 1000L)
        engine.start(sessionId)
        val loop = SimulatedAudioLoop(engine)

        val shortBurst = 3
        val shortGap = 5
        val scenario = SimulatedAudioLoop.Scenario(
            name = "re-trigger_during_trailing",
            segments = listOf(
                SimulatedAudioLoop.Segment({ TestAudio.triggerLevel() }, shortBurst, "initial burst"),
                SimulatedAudioLoop.Segment({ TestAudio.silence() }, shortGap, "short gap"),
                SimulatedAudioLoop.Segment({ TestAudio.triggerLevel() }, shortBurst, "re-trigger"),
                SimulatedAudioLoop.Segment(
                    { TestAudio.silence() },
                    (1000L / SimulatedAudioLoop.FRAME_INTERVAL_MS).toInt() + 10,
                    "final silence",
                ),
            ),
        )

        val result = loop.run(scenario)
        assertTrue(engine.currentState is RecordingState.Monitoring, "Should end in Monitoring")
    }

    @Test
    fun `buffer stays bounded during long monitoring`() {
        val engine = createEngine()
        engine.start(sessionId)

        val loop = SimulatedAudioLoop(engine)
        loop.run(Scenarios.longMonitoring(durationMinutes = 5))

        assertTrue(engine.buffer.size <= engine.buffer.capacity, "Buffer should be bounded by capacity")
        assertTrue(engine.currentState is RecordingState.Monitoring, "Should remain in Monitoring")
    }

    @Test
    fun `state transitions are correct across full cycle`() {
        val engine = createEngine(tailTimeoutMs = 100L)
        engine.start(sessionId)
        val loop = SimulatedAudioLoop(engine)
        val result = loop.run(Scenarios.silenceThenTrigger(
            silenceDurationMs = 1000,
            speechDurationMs = 500,
            tailTimeoutMs = 100,
        ))

        val seenStates = result.frameDetails.flatMap { listOf(it.stateBefore, it.stateAfter) }.toSet()
        assertTrue(seenStates.any { it is RecordingState.Monitoring }, "Should pass through Monitoring")
        assertTrue(seenStates.any { it is RecordingState.Recording }, "Should pass through Recording")
        assertTrue(seenStates.any { it is RecordingState.Trailing }, "Should pass through Trailing")

        val hasFinalizingEffects = result.totalEffects.any {
            it == RecordingEffect.CloseClip || it == RecordingEffect.StopWriter
        } && result.totalEffects.any { it == RecordingEffect.NotifyUi }
        assertTrue(hasFinalizingEffects, "Should trigger Finalizing effects (CloseClip+StopWriter then NotifyUi)")
    }

    @Test
    fun `stop during recording produces cleanup effects`() {
        val engine = createEngine(tailTimeoutMs = 5000L)
        engine.start(sessionId)
        val loop = SimulatedAudioLoop(engine)

        loop.run(SimulatedAudioLoop.Scenario(
            name = "trigger_only",
            segments = listOf(
                SimulatedAudioLoop.Segment({ TestAudio.triggerLevel() }, 5, "trigger"),
            ),
        ))

        assertTrue(engine.currentState is RecordingState.Recording, "Should be Recording after trigger")

        val stopEffects = engine.stop()
        assertEquals(
            listOf(
                RecordingEffect.CloseClip,
                RecordingEffect.StopWriter,
                RecordingEffect.EndSession,
            ),
            stopEffects,
        )
        assertEquals(RecordingState.Off, engine.currentState)
    }
}
