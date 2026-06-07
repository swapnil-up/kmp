package com.soundsentinel.core.engine

import com.soundsentinel.core.RecordingEffect
import com.soundsentinel.core.RecordingState
import com.soundsentinel.core.Settings
import com.soundsentinel.core.audio.TriggerDetector
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class RecordingEngineTest {

    private val sessionId = Uuid.random()
    private val tailMs = RecordingEngine.DEFAULT_TAIL_TIMEOUT_MS
    private val frameMs = RecordingEngine.ANALYSIS_INTERVAL_MS

    private fun createEngine(
        tailTimeoutMs: Long = RecordingEngine.DEFAULT_TAIL_TIMEOUT_MS,
    ): RecordingEngine {
        val engine = RecordingEngine(
            detector = TriggerDetector(0.3f, 0.15f, smoothingWindow = 1),
        )
        engine.updateSettings(Settings(
            triggerThreshold = 0.3f,
            releaseThreshold = 0.15f,
            tailTimeoutMs = tailTimeoutMs,
        ))
        return engine
    }

    @Test
    fun `initial state is Off`() {
        val engine = createEngine()
        assertEquals(RecordingState.Off, engine.currentState)
        assertNull(engine.sessionId)
    }

    @Test
    fun `start transitions to Monitoring`() {
        val engine = createEngine()
        val effects = engine.start(sessionId)
        assertTrue(engine.currentState is RecordingState.Monitoring)
        assertEquals(sessionId, engine.sessionId)
        assertEquals(listOf(RecordingEffect.StartSession), effects)
    }

    @Test
    fun `stop returns to Off`() {
        val engine = createEngine()
        engine.start(sessionId)
        val effects = engine.stop()
        assertEquals(RecordingState.Off, engine.currentState)
        assertEquals(listOf(RecordingEffect.EndSession), effects)
    }

    @Test
    fun `silent monitoring produces no effects`() {
        val engine = createEngine()
        engine.start(sessionId)
        val effects = engine.processFrame(TestAudio.silence(), 0L)
        assertTrue(effects.isEmpty())
        assertTrue(engine.currentState is RecordingState.Monitoring)
    }

    @Test
    fun `loud audio triggers recording`() {
        val engine = createEngine()
        engine.start(sessionId)
        val effects = engine.processFrame(TestAudio.triggerLevel(), 0L)
        assertTrue(engine.currentState is RecordingState.Recording)
        assertEquals(
            listOf(RecordingEffect.OpenClip, RecordingEffect.StartWriter, RecordingEffect.FlushPreBuffer),
            effects,
        )
    }

    @Test
    fun `quiet after recording enters trailing`() {
        val engine = createEngine()
        engine.start(sessionId)
        engine.processFrame(TestAudio.triggerLevel(), 0L)
        val effects = engine.processFrame(TestAudio.ambientLevel(), frameMs)
        assertTrue(engine.currentState is RecordingState.Trailing)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `tail timeout finalizes and returns to monitoring`() {
        val engine = createEngine(tailTimeoutMs = 100L)
        engine.start(sessionId)
        engine.processFrame(TestAudio.triggerLevel(), 0L)
        engine.processFrame(TestAudio.ambientLevel(), frameMs)

        val effects = engine.processFrame(TestAudio.silence(), 1000L)
        assertTrue(engine.currentState is RecordingState.Monitoring)
        assertEquals(
            listOf(RecordingEffect.CloseClip, RecordingEffect.StopWriter, RecordingEffect.NotifyUi),
            effects,
        )
    }

    @Test
    fun `re-trigger during trailing returns to recording without new clip`() {
        val engine = createEngine()
        engine.start(sessionId)
        engine.processFrame(TestAudio.triggerLevel(), 0L)
        engine.processFrame(TestAudio.ambientLevel(), frameMs)
        assertTrue(engine.currentState is RecordingState.Trailing)

        val effects = engine.processFrame(TestAudio.triggerLevel(), frameMs * 2)
        assertTrue(engine.currentState is RecordingState.Recording)
        assertEquals(
            emptyList(),
            effects,
            "Re-trigger during trailing should re-use existing clip, not open a new one",
        )
    }

    @Test
    fun `stop during recording cleans up`() {
        val engine = createEngine()
        engine.start(sessionId)
        engine.processFrame(TestAudio.triggerLevel(), 0L)
        val effects = engine.stop()
        assertEquals(RecordingState.Off, engine.currentState)
        assertEquals(
            listOf(RecordingEffect.CloseClip, RecordingEffect.StopWriter, RecordingEffect.EndSession),
            effects,
        )
    }

    @Test
    fun `stop during trailing cleans up`() {
        val engine = createEngine()
        engine.start(sessionId)
        engine.processFrame(TestAudio.triggerLevel(), 0L)
        engine.processFrame(TestAudio.ambientLevel(), frameMs)
        val effects = engine.stop()
        assertEquals(RecordingState.Off, engine.currentState)
        assertEquals(
            listOf(RecordingEffect.CloseClip, RecordingEffect.StopWriter, RecordingEffect.EndSession),
            effects,
        )
    }

    @Test
    fun `error returns to Off with cleanup`() {
        val engine = createEngine()
        engine.start(sessionId)
        engine.processFrame(TestAudio.triggerLevel(), 0L)
        val effects = engine.error()
        assertEquals(RecordingState.Off, engine.currentState)
        assertEquals(
            listOf(RecordingEffect.CloseClip, RecordingEffect.StopWriter, RecordingEffect.EndSession),
            effects,
        )
    }

    @Test
    fun `buffer accumulates audio during monitoring`() {
        val engine = createEngine()
        engine.start(sessionId)
        repeat(10) { engine.processFrame(TestAudio.silence(), it * frameMs) }
        assertFalse(engine.buffer.isEmpty)
        assertTrue(engine.buffer.size <= engine.buffer.capacity)
    }

    @Test
    fun `hysteresis prevents toggle on mid-level audio`() {
        val engine = createEngine()
        engine.start(sessionId)
        engine.processFrame(TestAudio.triggerLevel(), 0L)
        assertTrue(engine.currentState is RecordingState.Recording)

        val midLevel = TestAudio.level(rms = 0.2f)
        repeat(5) { i ->
            engine.processFrame(midLevel, frameMs * (i + 1))
        }
        assertTrue(engine.currentState is RecordingState.Recording, "should stay in Recording due to hysteresis")
    }

    @Test
    fun `full lifecycle cycle`() {
        val engine = createEngine(tailTimeoutMs = 100L)
        engine.start(sessionId)
        assertTrue(engine.currentState is RecordingState.Monitoring)

        engine.processFrame(TestAudio.triggerLevel(), 0L)
        assertTrue(engine.currentState is RecordingState.Recording)

        engine.processFrame(TestAudio.ambientLevel(), frameMs)
        assertTrue(engine.currentState is RecordingState.Trailing)

        engine.processFrame(TestAudio.silence(), 1000L)
        assertTrue(engine.currentState is RecordingState.Monitoring, "should return to Monitoring: ${engine.currentState}")

        val stopEffects = engine.stop()
        assertEquals(RecordingState.Off, engine.currentState)
        assertEquals(listOf(RecordingEffect.EndSession), stopEffects)
    }

    @Test
    fun `reset restores initial state`() {
        val engine = createEngine()
        engine.start(sessionId)
        engine.processFrame(TestAudio.triggerLevel(), 0L)
        engine.reset()
        assertEquals(RecordingState.Off, engine.currentState)
        assertNull(engine.sessionId)
        assertTrue(engine.buffer.isEmpty)
        assertFalse(engine.detector.isTriggered)
    }

    @Test
    fun `can start after stop`() {
        val engine = createEngine()
        engine.start(sessionId)
        engine.stop()
        val sessionId2 = Uuid.random()
        val effects = engine.start(sessionId2)
        assertTrue(engine.currentState is RecordingState.Monitoring)
        assertEquals(sessionId2, engine.sessionId)
        assertEquals(listOf(RecordingEffect.StartSession), effects)
    }
}
