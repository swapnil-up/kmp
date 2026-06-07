package com.soundsentinel.core.state

import com.soundsentinel.core.RecordingEffect
import com.soundsentinel.core.RecordingEvent
import com.soundsentinel.core.RecordingState
import com.soundsentinel.core.Transition

object RecordingStateMachine {

    fun reduce(
        current: RecordingState,
        event: RecordingEvent
    ): Transition {
        return when (event) {
            is RecordingEvent.StartMonitoring -> onStartMonitoring(current, event)
            is RecordingEvent.StopMonitoring -> onStopMonitoring(current)
            is RecordingEvent.SoundDetected -> onSoundDetected(current, event)
            is RecordingEvent.SoundLost -> onSoundLost(current, event)
            is RecordingEvent.TailExpired -> onTailExpired(current)
            is RecordingEvent.FinalizationComplete -> onFinalizationComplete(current)
            is RecordingEvent.RecoveryComplete -> onRecoveryComplete(current, event)
            is RecordingEvent.ForceStopClip -> onForceStopClip(current)
            is RecordingEvent.Error -> onError(current)
        }
    }

    private fun onStartMonitoring(
        current: RecordingState,
        event: RecordingEvent.StartMonitoring
    ): Transition {
        if (current !is RecordingState.Off) return Transition.None
        return Transition.Valid(
            newState = RecordingState.Monitoring(sessionId = event.sessionId),
            effects = listOf(RecordingEffect.StartSession)
        )
    }

    private fun onStopMonitoring(current: RecordingState): Transition {
        return when (current) {
            is RecordingState.Off -> Transition.None

            is RecordingState.Monitoring -> Transition.Valid(
                newState = RecordingState.Off,
                effects = listOf(RecordingEffect.EndSession)
            )

            is RecordingState.Recording -> Transition.Valid(
                newState = RecordingState.Off,
                effects = listOf(
                    RecordingEffect.CloseClip,
                    RecordingEffect.StopWriter,
                    RecordingEffect.EndSession
                )
            )

            is RecordingState.Trailing -> Transition.Valid(
                newState = RecordingState.Off,
                effects = listOf(
                    RecordingEffect.CloseClip,
                    RecordingEffect.StopWriter,
                    RecordingEffect.EndSession
                )
            )

            is RecordingState.Finalizing -> Transition.Valid(
                newState = RecordingState.Off,
                effects = listOf(RecordingEffect.EndSession)
            )
        }
    }

    private fun onSoundDetected(
        current: RecordingState,
        event: RecordingEvent.SoundDetected
    ): Transition {
        return when (current) {
            is RecordingState.Monitoring -> Transition.Valid(
                newState = RecordingState.Recording(
                    sessionId = current.sessionId,
                    clipId = event.clipId,
                    startedAt = event.timestamp
                ),
                effects = listOf(
                    RecordingEffect.OpenClip,
                    RecordingEffect.StartWriter,
                    RecordingEffect.FlushPreBuffer
                )
            )

            is RecordingState.Trailing -> Transition.Valid(
                newState = RecordingState.Recording(
                    sessionId = current.sessionId,
                    clipId = current.clipId,
                    startedAt = event.timestamp
                ),
                effects = emptyList()
            )

            else -> Transition.None
        }
    }

    private fun onSoundLost(
        current: RecordingState,
        event: RecordingEvent.SoundLost,
    ): Transition {
        if (current !is RecordingState.Recording) return Transition.None
        return Transition.Valid(
            newState = RecordingState.Trailing(
                sessionId = current.sessionId,
                clipId = current.clipId,
                silenceStarted = event.timestamp
            ),
            effects = emptyList()
        )
    }

    private fun onTailExpired(current: RecordingState): Transition {
        if (current !is RecordingState.Trailing) return Transition.None
        return Transition.Valid(
            newState = RecordingState.Finalizing(sessionId = current.sessionId, clipId = current.clipId),
            effects = listOf(
                RecordingEffect.CloseClip,
                RecordingEffect.StopWriter
            )
        )
    }

    private fun onFinalizationComplete(current: RecordingState): Transition {
        if (current !is RecordingState.Finalizing) return Transition.None
        return Transition.Valid(
            newState = RecordingState.Monitoring(sessionId = current.sessionId),
            effects = listOf(RecordingEffect.NotifyUi)
        )
    }

    private fun onRecoveryComplete(
        current: RecordingState,
        event: RecordingEvent.RecoveryComplete
    ): Transition {
        if (current !is RecordingState.Off) return Transition.None
        return Transition.Valid(
            newState = RecordingState.Monitoring(sessionId = event.sessionId),
            effects = listOf(RecordingEffect.RecoverPending)
        )
    }

    private fun onForceStopClip(current: RecordingState): Transition {
        return when (current) {
            is RecordingState.Recording -> Transition.Valid(
                newState = RecordingState.Monitoring(sessionId = current.sessionId),
                effects = listOf(
                    RecordingEffect.CloseClip,
                    RecordingEffect.StopWriter,
                    RecordingEffect.NotifyUi
                )
            )
            is RecordingState.Trailing -> Transition.Valid(
                newState = RecordingState.Monitoring(sessionId = current.sessionId),
                effects = listOf(
                    RecordingEffect.CloseClip,
                    RecordingEffect.StopWriter,
                    RecordingEffect.NotifyUi
                )
            )
            else -> Transition.None
        }
    }

    private fun onError(current: RecordingState): Transition {
        return Transition.Valid(
            newState = RecordingState.Off,
            effects = cleanupEffects(current)
        )
    }

    private fun cleanupEffects(state: RecordingState): List<RecordingEffect> {
        return when (state) {
            is RecordingState.Off -> emptyList()
            is RecordingState.Monitoring -> listOf(RecordingEffect.EndSession)
            is RecordingState.Recording -> listOf(
                RecordingEffect.CloseClip,
                RecordingEffect.StopWriter,
                RecordingEffect.EndSession
            )
            is RecordingState.Trailing -> listOf(
                RecordingEffect.CloseClip,
                RecordingEffect.StopWriter,
                RecordingEffect.EndSession
            )
            is RecordingState.Finalizing -> listOf(RecordingEffect.EndSession)
        }
    }
}
