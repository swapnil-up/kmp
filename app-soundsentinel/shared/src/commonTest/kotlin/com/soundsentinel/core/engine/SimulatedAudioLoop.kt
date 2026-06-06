package com.soundsentinel.core.engine

import com.soundsentinel.core.RecordingEffect
import com.soundsentinel.core.RecordingState

private val FRAME_INTERVAL_MS: Long = RecordingEngine.ANALYSIS_INTERVAL_MS

class SimulatedAudioLoop(
    private val engine: RecordingEngine,
) {
    companion object {
        val FRAME_INTERVAL_MS: Long = RecordingEngine.ANALYSIS_INTERVAL_MS
    }

    fun interface FrameGenerator {
        fun generate(globalFrameIndex: Int): ShortArray
    }

    data class Segment(
        val generator: FrameGenerator,
        val frameCount: Int,
        val label: String = "",
    )

    data class Scenario(
        val name: String,
        val segments: List<Segment>,
    )

    data class FrameEffects(
        val timeMs: Long,
        val effects: List<RecordingEffect>,
        val stateBefore: RecordingState,
        val stateAfter: RecordingState,
        val frameIndex: Int,
    )

    data class ScenarioResult(
        val name: String,
        val frameDetails: List<FrameEffects>,
        val totalEffects: List<RecordingEffect>,
        val stateHistory: List<RecordingState>,
        val totalFrames: Int,
    ) {
        val finalState: RecordingState get() = stateHistory.last()
    }

    fun run(scenario: Scenario): ScenarioResult {
        val frameDetails = mutableListOf<FrameEffects>()
        val stateHistory = mutableListOf<RecordingState>()
        var frameIndex = 0
        var timeMs = 0L

        for (segment in scenario.segments) {
            repeat(segment.frameCount) {
                val frame = segment.generator.generate(frameIndex)
                val stateBefore = engine.currentState
                val effects = engine.processFrame(frame, timeMs)
                val stateAfter = engine.currentState
                frameDetails.add(
                    FrameEffects(
                        timeMs = timeMs,
                        effects = effects,
                        stateBefore = stateBefore,
                        stateAfter = stateAfter,
                        frameIndex = frameIndex,
                    )
                )
                stateHistory.add(stateAfter)
                frameIndex++
                timeMs += FRAME_INTERVAL_MS
            }
        }

        return ScenarioResult(
            name = scenario.name,
            frameDetails = frameDetails,
            totalEffects = frameDetails.flatMap { it.effects },
            stateHistory = stateHistory,
            totalFrames = frameIndex,
        )
    }
}

object Scenarios {

    fun silenceThenTrigger(
        silenceDurationMs: Long = 5000,
        speechDurationMs: Long = 3000,
        tailTimeoutMs: Long = 5000,
    ): SimulatedAudioLoop.Scenario {
        val silenceFrames = (silenceDurationMs / FRAME_INTERVAL_MS).toInt()
        val speechFrames = (speechDurationMs / FRAME_INTERVAL_MS).toInt()
        val tailFrames = (tailTimeoutMs / FRAME_INTERVAL_MS).toInt() + 10
        return SimulatedAudioLoop.Scenario(
            name = "silence_then_trigger",
            segments = listOf(
                SimulatedAudioLoop.Segment({ TestAudio.silence() }, silenceFrames, "ambient silence"),
                SimulatedAudioLoop.Segment({ TestAudio.triggerLevel() }, speechFrames, "loud speech"),
                SimulatedAudioLoop.Segment({ TestAudio.silence() }, tailFrames, "post-speech silence"),
            ),
        )
    }

    fun triggerImmediately(tailTimeoutMs: Long = 5000L): SimulatedAudioLoop.Scenario {
        val speechFrames = 30
        val tailFrames = (tailTimeoutMs / FRAME_INTERVAL_MS).toInt() + 10
        return SimulatedAudioLoop.Scenario(
            name = "trigger_immediately",
            segments = listOf(
                SimulatedAudioLoop.Segment({ TestAudio.triggerLevel() }, speechFrames, "loud speech"),
                SimulatedAudioLoop.Segment({ TestAudio.silence() }, tailFrames, "silence"),
            ),
        )
    }

    fun burstPattern(tailTimeoutMs: Long = 5000L): SimulatedAudioLoop.Scenario {
        val short = 5
        val gap = ((tailTimeoutMs / FRAME_INTERVAL_MS).toInt()) / 2
        return SimulatedAudioLoop.Scenario(
            name = "burst_pattern",
            segments = listOf(
                SimulatedAudioLoop.Segment({ TestAudio.triggerLevel() }, short, "burst 1"),
                SimulatedAudioLoop.Segment({ TestAudio.silence() }, gap, "pause (within tail)"),
                SimulatedAudioLoop.Segment({ TestAudio.triggerLevel() }, short, "burst 2"),
                SimulatedAudioLoop.Segment({ TestAudio.silence() }, gap, "pause (within tail)"),
                SimulatedAudioLoop.Segment({ TestAudio.triggerLevel() }, short, "burst 3"),
                SimulatedAudioLoop.Segment(
                    { TestAudio.silence() },
                    (tailTimeoutMs / FRAME_INTERVAL_MS).toInt() + 10,
                    "final silence",
                ),
            ),
        )
    }

    fun rapidToggling(): SimulatedAudioLoop.Scenario {
        val segments = mutableListOf<SimulatedAudioLoop.Segment>()
        repeat(10) { i ->
            segments.add(SimulatedAudioLoop.Segment({ TestAudio.triggerLevel() }, 2, "on_$i"))
            segments.add(SimulatedAudioLoop.Segment({ TestAudio.silence() }, 3, "off_$i"))
        }
        segments.add(SimulatedAudioLoop.Segment({ TestAudio.silence() }, 60, "final_silence"))
        return SimulatedAudioLoop.Scenario(name = "rapid_toggling", segments = segments)
    }

    fun longMonitoring(durationMinutes: Int = 10): SimulatedAudioLoop.Scenario {
        val silenceFrames = durationMinutes * 60 * (1000 / FRAME_INTERVAL_MS).toInt()
        return SimulatedAudioLoop.Scenario(
            name = "long_monitoring",
            segments = listOf(
                SimulatedAudioLoop.Segment(
                    { TestAudio.silence() },
                    silenceFrames,
                    "silence ($durationMinutes min)",
                ),
            ),
        )
    }

    fun midLevelOnly(): SimulatedAudioLoop.Scenario {
        val frames = 100
        return SimulatedAudioLoop.Scenario(
            name = "mid_level_only",
            segments = listOf(
                SimulatedAudioLoop.Segment({ TestAudio.level(rms = 0.2f) }, frames, "mid-level ambient"),
            ),
        )
    }
}
