package com.soundsentinel.core.state

import com.soundsentinel.core.RecordingEffect
import com.soundsentinel.core.RecordingEvent
import com.soundsentinel.core.RecordingState
import kotlinx.datetime.Instant
import kotlin.uuid.Uuid
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RecordingStateMachineTest {

    private val machine = RecordingStateMachine
    private val sessionId = Uuid.random()
    private val clipId = Uuid.random()
    private val timestamp = Instant.fromEpochMilliseconds(1_000_000_000)

    @Test
    fun `start monitoring transitions Off to Monitoring`() {
        val result = machine.reduce(
            RecordingState.Off,
            RecordingEvent.StartMonitoring(sessionId)
        )
        assertTrue(result.newState is RecordingState.Monitoring)
        assertEquals(sessionId, (result.newState as RecordingState.Monitoring).sessionId)
        assertEquals(listOf(RecordingEffect.StartSession), result.effects)
    }

    @Test
    fun `start monitoring from non-Off is ignored`() {
        val monitoring = RecordingState.Monitoring(sessionId)
        val result = machine.reduce(monitoring, RecordingEvent.StartMonitoring(sessionId))
        assertEquals(monitoring, result.newState)
        assertTrue(result.effects.isEmpty())
    }

    @Test
    fun `stop monitoring from Monitoring returns to Off`() {
        val monitoring = RecordingState.Monitoring(sessionId)
        val result = machine.reduce(monitoring, RecordingEvent.StopMonitoring)
        assertEquals(RecordingState.Off, result.newState)
        assertEquals(listOf(RecordingEffect.EndSession), result.effects)
    }

    @Test
    fun `stop monitoring from Recording returns to Off with cleanup`() {
        val recording = RecordingState.Recording(sessionId, clipId, timestamp)
        val result = machine.reduce(recording, RecordingEvent.StopMonitoring)
        assertEquals(RecordingState.Off, result.newState)
        assertEquals(
            listOf(RecordingEffect.CloseClip, RecordingEffect.StopWriter, RecordingEffect.EndSession),
            result.effects
        )
    }

    @Test
    fun `stop monitoring from Trailing returns to Off with cleanup`() {
        val trailing = RecordingState.Trailing(sessionId, clipId, timestamp)
        val result = machine.reduce(trailing, RecordingEvent.StopMonitoring)
        assertEquals(RecordingState.Off, result.newState)
        assertEquals(
            listOf(RecordingEffect.CloseClip, RecordingEffect.StopWriter, RecordingEffect.EndSession),
            result.effects
        )
    }

    @Test
    fun `stop monitoring from Finalizing returns to Off with EndSession`() {
        val finalizing = RecordingState.Finalizing(sessionId, clipId)
        val result = machine.reduce(finalizing, RecordingEvent.StopMonitoring)
        assertEquals(RecordingState.Off, result.newState)
        assertEquals(listOf(RecordingEffect.EndSession), result.effects)
    }

    @Test
    fun `stop monitoring from Off is ignored`() {
        val result = machine.reduce(RecordingState.Off, RecordingEvent.StopMonitoring)
        assertEquals(RecordingState.Off, result.newState)
        assertTrue(result.effects.isEmpty())
    }

    @Test
    fun `sound detected while Monitoring transitions to Recording`() {
        val monitoring = RecordingState.Monitoring(sessionId)
        val result = machine.reduce(
            monitoring,
            RecordingEvent.SoundDetected(clipId, timestamp)
        )
        assertTrue(result.newState is RecordingState.Recording)
        val recording = result.newState as RecordingState.Recording
        assertEquals(clipId, recording.clipId)
        assertEquals(timestamp, recording.startedAt)
        assertEquals(
            listOf(RecordingEffect.OpenClip, RecordingEffect.FlushPreBuffer, RecordingEffect.StartWriter),
            result.effects
        )
    }

    @Test
    fun `sound detected while Trailing returns to Recording`() {
        val trailing = RecordingState.Trailing(sessionId, clipId, timestamp)
        val result = machine.reduce(
            trailing,
            RecordingEvent.SoundDetected(clipId, timestamp)
        )
        assertTrue(result.newState is RecordingState.Recording)
        assertEquals(clipId, (result.newState as RecordingState.Recording).clipId)
    }

    @Test
    fun `sound detected while Recording is ignored`() {
        val recording = RecordingState.Recording(sessionId, clipId, timestamp)
        val result = machine.reduce(recording, RecordingEvent.SoundDetected(clipId, timestamp))
        assertEquals(recording, result.newState)
        assertTrue(result.effects.isEmpty())
    }

    @Test
    fun `sound detected while Off is ignored`() {
        val result = machine.reduce(RecordingState.Off, RecordingEvent.SoundDetected(clipId, timestamp))
        assertEquals(RecordingState.Off, result.newState)
        assertTrue(result.effects.isEmpty())
    }

    @Test
    fun `sound lost while Recording transitions to Trailing`() {
        val recording = RecordingState.Recording(sessionId, clipId, timestamp)
        val result = machine.reduce(recording, RecordingEvent.SoundLost(timestamp))
        assertTrue(result.newState is RecordingState.Trailing)
        val trailing = result.newState as RecordingState.Trailing
        assertEquals(clipId, trailing.clipId)
        assertEquals(timestamp, trailing.silenceStarted)
        assertTrue(result.effects.isEmpty())
    }

    @Test
    fun `sound lost while Monitoring is ignored`() {
        val monitoring = RecordingState.Monitoring(sessionId)
        val result = machine.reduce(monitoring, RecordingEvent.SoundLost(timestamp))
        assertEquals(monitoring, result.newState)
        assertTrue(result.effects.isEmpty())
    }

    @Test
    fun `tail expired while Trailing transitions to Finalizing`() {
        val trailing = RecordingState.Trailing(sessionId, clipId, timestamp)
        val result = machine.reduce(trailing, RecordingEvent.TailExpired)
        assertTrue(result.newState is RecordingState.Finalizing)
        val finalizing = result.newState as RecordingState.Finalizing
        assertEquals(clipId, finalizing.clipId)
        assertEquals(
            listOf(RecordingEffect.CloseClip, RecordingEffect.StopWriter),
            result.effects
        )
    }

    @Test
    fun `tail expired while not Trailing is ignored`() {
        val monitoring = RecordingState.Monitoring(sessionId)
        val result = machine.reduce(monitoring, RecordingEvent.TailExpired)
        assertEquals(monitoring, result.newState)
        assertTrue(result.effects.isEmpty())
    }

    @Test
    fun `finalization complete while Finalizing returns to Monitoring`() {
        val finalizing = RecordingState.Finalizing(sessionId, clipId)
        val result = machine.reduce(finalizing, RecordingEvent.FinalizationComplete)
        assertTrue(result.newState is RecordingState.Monitoring)
        assertEquals(sessionId, (result.newState as RecordingState.Monitoring).sessionId)
        assertEquals(listOf(RecordingEffect.NotifyUi), result.effects)
    }

    @Test
    fun `finalization complete while not Finalizing is ignored`() {
        val monitoring = RecordingState.Monitoring(sessionId)
        val result = machine.reduce(monitoring, RecordingEvent.FinalizationComplete)
        assertEquals(monitoring, result.newState)
        assertTrue(result.effects.isEmpty())
    }

    @Test
    fun `recovery complete while Off transitions to Monitoring`() {
        val result = machine.reduce(RecordingState.Off, RecordingEvent.RecoveryComplete(sessionId))
        assertTrue(result.newState is RecordingState.Monitoring)
        assertEquals(listOf(RecordingEffect.RecoverPending), result.effects)
    }

    @Test
    fun `error from any state returns to Off with cleanup`() {
        val states = listOf(
            RecordingState.Off,
            RecordingState.Monitoring(sessionId),
            RecordingState.Recording(sessionId, clipId, timestamp),
            RecordingState.Trailing(sessionId, clipId, timestamp),
            RecordingState.Finalizing(sessionId, clipId)
        )
        for (state in states) {
            val result = machine.reduce(state, RecordingEvent.Error(RuntimeException("test")))
            assertEquals(RecordingState.Off, result.newState, "Failed for $state")
        }
    }

    @Test
    fun `full lifecycle transition`() {
        val s1 = machine.reduce(RecordingState.Off, RecordingEvent.StartMonitoring(sessionId))
        assertTrue(s1.newState is RecordingState.Monitoring)

        val s2 = machine.reduce(s1.newState, RecordingEvent.SoundDetected(clipId, timestamp))
        assertTrue(s2.newState is RecordingState.Recording)

        val s3 = machine.reduce(s2.newState, RecordingEvent.SoundLost(timestamp))
        assertTrue(s3.newState is RecordingState.Trailing)

        val s4 = machine.reduce(s3.newState, RecordingEvent.TailExpired)
        assertTrue(s4.newState is RecordingState.Finalizing)

        val s5 = machine.reduce(s4.newState, RecordingEvent.FinalizationComplete)
        assertTrue(s5.newState is RecordingState.Monitoring)

        val s6 = machine.reduce(s5.newState, RecordingEvent.StopMonitoring)
        assertEquals(RecordingState.Off, s6.newState)
    }

    @Test
    fun `sound detected during trailing uses new clip`() {
        val monitoring = machine.reduce(
            RecordingState.Off,
            RecordingEvent.StartMonitoring(sessionId)
        ).newState

        val recorded = machine.reduce(
            monitoring,
            RecordingEvent.SoundDetected(clipId, timestamp)
        )
        val firstClipId = (recorded.newState as RecordingState.Recording).clipId

        val trailing = machine.reduce(recorded.newState, RecordingEvent.SoundLost(timestamp))

        val secondClipId = Uuid.random()
        val reRecorded = machine.reduce(
            trailing.newState,
            RecordingEvent.SoundDetected(secondClipId, timestamp)
        )
        val reClipId = (reRecorded.newState as RecordingState.Recording).clipId
        assertEquals(secondClipId, reClipId)
    }
}
