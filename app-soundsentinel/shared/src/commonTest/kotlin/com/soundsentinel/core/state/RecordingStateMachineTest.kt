package com.soundsentinel.core.state

import com.soundsentinel.core.RecordingEffect
import com.soundsentinel.core.RecordingEvent
import com.soundsentinel.core.RecordingState
import com.soundsentinel.core.Transition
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
        assertTrue(result is Transition.Valid)
        assertTrue(result.newState is RecordingState.Monitoring)
        assertEquals(sessionId, (result.newState as RecordingState.Monitoring).sessionId)
        assertEquals(listOf(RecordingEffect.StartSession), result.effects)
    }

    @Test
    fun `start monitoring from non-Off is ignored`() {
        val monitoring = RecordingState.Monitoring(sessionId)
        assertTrue(machine.reduce(monitoring, RecordingEvent.StartMonitoring(sessionId)) is Transition.None)
    }

    @Test
    fun `stop monitoring from Monitoring returns to Off`() {
        val monitoring = RecordingState.Monitoring(sessionId)
        val result = machine.reduce(monitoring, RecordingEvent.StopMonitoring) as Transition.Valid
        assertEquals(RecordingState.Off, result.newState)
        assertEquals(listOf(RecordingEffect.EndSession), result.effects)
    }

    @Test
    fun `stop monitoring from Recording returns to Off with cleanup`() {
        val recording = RecordingState.Recording(sessionId, clipId, timestamp)
        val result = machine.reduce(recording, RecordingEvent.StopMonitoring) as Transition.Valid
        assertEquals(RecordingState.Off, result.newState)
        assertEquals(
            listOf(RecordingEffect.CloseClip, RecordingEffect.StopWriter, RecordingEffect.EndSession),
            result.effects
        )
    }

    @Test
    fun `stop monitoring from Trailing returns to Off with cleanup`() {
        val trailing = RecordingState.Trailing(sessionId, clipId, timestamp)
        val result = machine.reduce(trailing, RecordingEvent.StopMonitoring) as Transition.Valid
        assertEquals(RecordingState.Off, result.newState)
        assertEquals(
            listOf(RecordingEffect.CloseClip, RecordingEffect.StopWriter, RecordingEffect.EndSession),
            result.effects
        )
    }

    @Test
    fun `stop monitoring from Finalizing returns to Off with EndSession`() {
        val finalizing = RecordingState.Finalizing(sessionId, clipId)
        val result = machine.reduce(finalizing, RecordingEvent.StopMonitoring) as Transition.Valid
        assertEquals(RecordingState.Off, result.newState)
        assertEquals(listOf(RecordingEffect.EndSession), result.effects)
    }

    @Test
    fun `stop monitoring from Off is ignored`() {
        assertTrue(machine.reduce(RecordingState.Off, RecordingEvent.StopMonitoring) is Transition.None)
    }

    @Test
    fun `sound detected while Monitoring transitions to Recording`() {
        val monitoring = RecordingState.Monitoring(sessionId)
        val result = machine.reduce(
            monitoring,
            RecordingEvent.SoundDetected(clipId, timestamp)
        )
        assertTrue(result is Transition.Valid)
        assertTrue(result.newState is RecordingState.Recording)
        val recording = result.newState as RecordingState.Recording
        assertEquals(clipId, recording.clipId)
        assertEquals(timestamp, recording.startedAt)
        assertEquals(
            listOf(RecordingEffect.OpenClip, RecordingEffect.StartWriter, RecordingEffect.FlushPreBuffer),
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
        assertTrue(result is Transition.Valid)
        assertTrue(result.newState is RecordingState.Recording)
        assertEquals(clipId, (result.newState as RecordingState.Recording).clipId)
    }

    @Test
    fun `sound detected while Recording is ignored`() {
        val recording = RecordingState.Recording(sessionId, clipId, timestamp)
        assertTrue(machine.reduce(recording, RecordingEvent.SoundDetected(clipId, timestamp)) is Transition.None)
    }

    @Test
    fun `sound detected while Off is ignored`() {
        assertTrue(machine.reduce(RecordingState.Off, RecordingEvent.SoundDetected(clipId, timestamp)) is Transition.None)
    }

    @Test
    fun `sound lost while Recording transitions to Trailing`() {
        val recording = RecordingState.Recording(sessionId, clipId, timestamp)
        val result = machine.reduce(recording, RecordingEvent.SoundLost(timestamp))
        assertTrue(result is Transition.Valid)
        assertTrue(result.newState is RecordingState.Trailing)
        val trailing = result.newState as RecordingState.Trailing
        assertEquals(clipId, trailing.clipId)
        assertEquals(timestamp, trailing.silenceStarted)
        assertTrue(result.effects.isEmpty())
    }

    @Test
    fun `sound lost while Monitoring is ignored`() {
        val monitoring = RecordingState.Monitoring(sessionId)
        assertTrue(machine.reduce(monitoring, RecordingEvent.SoundLost(timestamp)) is Transition.None)
    }

    @Test
    fun `tail expired while Trailing transitions to Finalizing`() {
        val trailing = RecordingState.Trailing(sessionId, clipId, timestamp)
        val result = machine.reduce(trailing, RecordingEvent.TailExpired)
        assertTrue(result is Transition.Valid)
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
        assertTrue(machine.reduce(monitoring, RecordingEvent.TailExpired) is Transition.None)
    }

    @Test
    fun `finalization complete while Finalizing returns to Monitoring`() {
        val finalizing = RecordingState.Finalizing(sessionId, clipId)
        val result = machine.reduce(finalizing, RecordingEvent.FinalizationComplete)
        assertTrue(result is Transition.Valid)
        assertTrue(result.newState is RecordingState.Monitoring)
        assertEquals(sessionId, (result.newState as RecordingState.Monitoring).sessionId)
        assertEquals(listOf(RecordingEffect.NotifyUi), result.effects)
    }

    @Test
    fun `finalization complete while not Finalizing is ignored`() {
        val monitoring = RecordingState.Monitoring(sessionId)
        assertTrue(machine.reduce(monitoring, RecordingEvent.FinalizationComplete) is Transition.None)
    }

    @Test
    fun `recovery complete while Off transitions to Monitoring`() {
        val result = machine.reduce(RecordingState.Off, RecordingEvent.RecoveryComplete(sessionId))
        assertTrue(result is Transition.Valid)
        assertTrue(result.newState is RecordingState.Monitoring)
        assertEquals(listOf(RecordingEffect.RecoverPending), result.effects)
    }

    @Test
    fun `error from any state returns to Off with cleanup`() {
        data class Case(val state: RecordingState, val expectedEffects: List<RecordingEffect>)
        val cases = listOf(
            Case(RecordingState.Off, emptyList()),
            Case(RecordingState.Monitoring(sessionId), listOf(RecordingEffect.EndSession)),
            Case(
                RecordingState.Recording(sessionId, clipId, timestamp),
                listOf(RecordingEffect.CloseClip, RecordingEffect.StopWriter, RecordingEffect.EndSession)
            ),
            Case(
                RecordingState.Trailing(sessionId, clipId, timestamp),
                listOf(RecordingEffect.CloseClip, RecordingEffect.StopWriter, RecordingEffect.EndSession)
            ),
            Case(RecordingState.Finalizing(sessionId, clipId), listOf(RecordingEffect.EndSession))
        )
        for ((state, expectedEffects) in cases) {
            val result = machine.reduce(state, RecordingEvent.Error(RuntimeException("test"))) as Transition.Valid
            assertEquals(RecordingState.Off, result.newState, "newState for $state")
            assertEquals(expectedEffects, result.effects, "effects for $state")
        }
    }

    @Test
    fun `full lifecycle transition`() {
        val s1 = machine.reduce(RecordingState.Off, RecordingEvent.StartMonitoring(sessionId))
        assertTrue(s1 is Transition.Valid && s1.newState is RecordingState.Monitoring)

        val s2 = machine.reduce(s1.newState, RecordingEvent.SoundDetected(clipId, timestamp))
        assertTrue(s2 is Transition.Valid && s2.newState is RecordingState.Recording)

        val s3 = machine.reduce(s2.newState, RecordingEvent.SoundLost(timestamp))
        assertTrue(s3 is Transition.Valid && s3.newState is RecordingState.Trailing)

        val s4 = machine.reduce(s3.newState, RecordingEvent.TailExpired)
        assertTrue(s4 is Transition.Valid && s4.newState is RecordingState.Finalizing)

        val s5 = machine.reduce(s4.newState, RecordingEvent.FinalizationComplete)
        assertTrue(s5 is Transition.Valid && s5.newState is RecordingState.Monitoring)

        val s6 = machine.reduce(s5.newState, RecordingEvent.StopMonitoring)
        assertTrue(s6 is Transition.Valid && s6.newState == RecordingState.Off)
    }

    @Test
    fun `force stop clip from Recording returns to Monitoring`() {
        val recording = RecordingState.Recording(sessionId, clipId, timestamp)
        val result = machine.reduce(recording, RecordingEvent.ForceStopClip)
        assertTrue(result is Transition.Valid)
        assertTrue(result.newState is RecordingState.Monitoring)
        assertEquals(
            listOf(RecordingEffect.CloseClip, RecordingEffect.StopWriter, RecordingEffect.NotifyUi),
            result.effects
        )
    }

    @Test
    fun `force stop clip from Trailing returns to Monitoring`() {
        val trailing = RecordingState.Trailing(sessionId, clipId, timestamp)
        val result = machine.reduce(trailing, RecordingEvent.ForceStopClip)
        assertTrue(result is Transition.Valid)
        assertTrue(result.newState is RecordingState.Monitoring)
        assertEquals(
            listOf(RecordingEffect.CloseClip, RecordingEffect.StopWriter, RecordingEffect.NotifyUi),
            result.effects
        )
    }

    @Test
    fun `force stop clip from Monitoring is ignored`() {
        assertTrue(machine.reduce(RecordingState.Monitoring(sessionId), RecordingEvent.ForceStopClip) is Transition.None)
    }

    @Test
    fun `force stop clip from Finalizing is ignored`() {
        assertTrue(machine.reduce(RecordingState.Finalizing(sessionId, clipId), RecordingEvent.ForceStopClip) is Transition.None)
    }

    @Test
    fun `force stop clip from Off is ignored`() {
        assertTrue(machine.reduce(RecordingState.Off, RecordingEvent.ForceStopClip) is Transition.None)
    }

    @Test
    fun `sound lost from Trailing is ignored`() {
        val trailing = RecordingState.Trailing(sessionId, clipId, timestamp)
        assertTrue(machine.reduce(trailing, RecordingEvent.SoundLost(timestamp)) is Transition.None)
    }

    @Test
    fun `sound lost from Finalizing is ignored`() {
        val finalizing = RecordingState.Finalizing(sessionId, clipId)
        assertTrue(machine.reduce(finalizing, RecordingEvent.SoundLost(timestamp)) is Transition.None)
    }

    @Test
    fun `sound lost from Off is ignored`() {
        assertTrue(machine.reduce(RecordingState.Off, RecordingEvent.SoundLost(timestamp)) is Transition.None)
    }

    @Test
    fun `tail expired from Recording is ignored`() {
        val recording = RecordingState.Recording(sessionId, clipId, timestamp)
        assertTrue(machine.reduce(recording, RecordingEvent.TailExpired) is Transition.None)
    }

    @Test
    fun `tail expired from Finalizing is ignored`() {
        val finalizing = RecordingState.Finalizing(sessionId, clipId)
        assertTrue(machine.reduce(finalizing, RecordingEvent.TailExpired) is Transition.None)
    }

    @Test
    fun `tail expired from Off is ignored`() {
        assertTrue(machine.reduce(RecordingState.Off, RecordingEvent.TailExpired) is Transition.None)
    }

    @Test
    fun `finalization complete from Recording is ignored`() {
        val recording = RecordingState.Recording(sessionId, clipId, timestamp)
        assertTrue(machine.reduce(recording, RecordingEvent.FinalizationComplete) is Transition.None)
    }

    @Test
    fun `finalization complete from Trailing is ignored`() {
        val trailing = RecordingState.Trailing(sessionId, clipId, timestamp)
        assertTrue(machine.reduce(trailing, RecordingEvent.FinalizationComplete) is Transition.None)
    }

    @Test
    fun `finalization complete from Off is ignored`() {
        assertTrue(machine.reduce(RecordingState.Off, RecordingEvent.FinalizationComplete) is Transition.None)
    }

    @Test
    fun `recovery complete from Monitoring is ignored`() {
        val monitoring = RecordingState.Monitoring(sessionId)
        assertTrue(machine.reduce(monitoring, RecordingEvent.RecoveryComplete(sessionId)) is Transition.None)
    }

    @Test
    fun `recovery complete from Recording is ignored`() {
        val recording = RecordingState.Recording(sessionId, clipId, timestamp)
        assertTrue(machine.reduce(recording, RecordingEvent.RecoveryComplete(sessionId)) is Transition.None)
    }

    @Test
    fun `recovery complete from Trailing is ignored`() {
        val trailing = RecordingState.Trailing(sessionId, clipId, timestamp)
        assertTrue(machine.reduce(trailing, RecordingEvent.RecoveryComplete(sessionId)) is Transition.None)
    }

    @Test
    fun `recovery complete from Finalizing is ignored`() {
        val finalizing = RecordingState.Finalizing(sessionId, clipId)
        assertTrue(machine.reduce(finalizing, RecordingEvent.RecoveryComplete(sessionId)) is Transition.None)
    }

    @Test
    fun `sound detected during trailing uses new clip`() {
        val monitoring = machine.reduce(
            RecordingState.Off,
            RecordingEvent.StartMonitoring(sessionId)
        )
        assertTrue(monitoring is Transition.Valid)

        val recorded = machine.reduce(
            monitoring.newState,
            RecordingEvent.SoundDetected(clipId, timestamp)
        )
        assertTrue(recorded is Transition.Valid)
        val firstClipId = (recorded.newState as RecordingState.Recording).clipId

        val trailing = machine.reduce(recorded.newState, RecordingEvent.SoundLost(timestamp))
        assertTrue(trailing is Transition.Valid)

        val secondClipId = Uuid.random()
        val reRecorded = machine.reduce(
            trailing.newState,
            RecordingEvent.SoundDetected(secondClipId, timestamp)
        )
        assertTrue(reRecorded is Transition.Valid)
        val reClipId = (reRecorded.newState as RecordingState.Recording).clipId
        assertEquals(firstClipId, reClipId, "Re-trigger during trailing should re-use existing clip")
    }
}
