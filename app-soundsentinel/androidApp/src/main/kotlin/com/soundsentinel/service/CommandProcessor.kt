@file:OptIn(kotlin.uuid.ExperimentalUuidApi::class)
package com.soundsentinel.service

import android.util.Log
import com.soundsentinel.core.AudioClip
import com.soundsentinel.core.AudioFormat
import com.soundsentinel.core.ClipStatus
import com.soundsentinel.core.RecordingEffect
import com.soundsentinel.core.RecordingState
import com.soundsentinel.core.engine.RecordingEngine
import com.soundsentinel.data.repository.AudioClipRepository
import com.soundsentinel.data.repository.SessionRepository
import com.soundsentinel.platform.WavFileWriter
import java.io.File
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlin.uuid.Uuid

class CommandProcessor(
    private val engine: RecordingEngine,
    private val sessionRepository: SessionRepository,
    private val audioClipRepository: AudioClipRepository,
    private val getFilesDir: () -> File,
    private val updateNotification: suspend () -> Unit,
) {
    private val effectsChannel = Channel<List<RecordingEffect>>(Channel.UNLIMITED)

    @Volatile
    var currentWriter: WavFileWriter? = null
        private set
    @Volatile
    var clipStartTime: Instant? = null
        private set
    @Volatile
    var activeClipId: Uuid? = null
        private set
    @Volatile
    var writerSetupPending = false
        private set

    var currentSessionId: Uuid? = null

    fun send(effects: List<RecordingEffect>) {
        effectsChannel.trySend(effects)
    }

    suspend fun effectsProcessor() {
        for (effects in effectsChannel) {
            try {
                handleEffects(effects)
            } catch (e: Exception) {
                Log.e(TAG, "effectsProcessor: error processing $effects", e)
            }
        }
    }

    fun forceStopClip() {
        val effects = engine.forceStopClip()
        effectsChannel.trySend(effects)
    }

    fun handleStopEffects(effects: List<RecordingEffect>) {
        for (effect in effects) {
            when (effect) {
                RecordingEffect.CloseClip -> {
                    val clipId = activeClipId
                    if (clipId != null) {
                        val duration = clipStartTime?.let {
                            Clock.System.now().toEpochMilliseconds() - it.toEpochMilliseconds()
                        } ?: 0
                        Log.i(TAG, "CloseClip: clipId=$clipId duration=$duration")
                        try {
                            runBlocking { audioClipRepository.complete(clipId, duration, ClipStatus.COMPLETED) }
                        } catch (e: Exception) {
                            Log.e(TAG, "CloseClip: DB complete failed", e)
                        }
                    }
                    activeClipId = null
                    clipStartTime = null
                }
                RecordingEffect.StopWriter -> {
                    try { currentWriter?.close() } catch (_: Exception) { }
                    currentWriter = null
                }
                RecordingEffect.EndSession -> {
                    val sid = currentSessionId ?: continue
                    try {
                        runBlocking { sessionRepository.closeSession(sid, Clock.System.now()) }
                    } catch (_: Exception) { }
                    currentSessionId = null
                }
                else -> {}
            }
        }
    }

    private suspend fun handleEffects(effects: List<RecordingEffect>) {
        effects.forEach { effect ->
            when (effect) {
                RecordingEffect.StartSession -> {
                    updateNotification()
                }

                RecordingEffect.EndSession -> {
                    val sid = currentSessionId ?: return@forEach
                    try {
                        sessionRepository.closeSession(sid, Clock.System.now())
                    } catch (_: Exception) { }
                    currentSessionId = null
                }

                RecordingEffect.OpenClip -> {
                    val state = engine.currentState
                    if (state !is RecordingState.Recording) {
                        Log.w(TAG, "OpenClip: state is $state, not Recording")
                        return@forEach
                    }
                    activeClipId = state.clipId
                    clipStartTime = state.startedAt
                    Log.i(TAG, "OpenClip: clipId=${state.clipId} sessionId=${state.sessionId}")
                    try {
                        audioClipRepository.create(
                            AudioClip(
                                id = state.clipId,
                                sessionId = state.sessionId,
                                path = clipPath(state.clipId),
                                format = AudioFormat.WAV,
                                sampleRate = RecordingEngine.SAMPLE_RATE,
                                channels = 1,
                                bitsPerSample = 16,
                                durationMs = 0,
                                status = ClipStatus.RECORDING,
                                createdAt = Clock.System.now(),
                            )
                        )
                        Log.i(TAG, "OpenClip: DB create succeeded")
                    } catch (e: Exception) {
                        Log.e(TAG, "OpenClip: DB create failed", e)
                    }
                }

                RecordingEffect.StartWriter -> {
                    writerSetupPending = true
                    val state = engine.currentState
                    if (state !is RecordingState.Recording) {
                        writerSetupPending = false
                        return@forEach
                    }
                    try {
                        val dir = File(getFilesDir(), "clips").apply { mkdirs() }
                        val file = File(dir, "${state.clipId}.wav")
                        val writer = WavFileWriter(file)
                        writer.open()
                        currentWriter = writer
                    } catch (_: Exception) { }
                }

                RecordingEffect.FlushPreBuffer -> {
                    try {
                        val preBuffer = engine.buffer.read(engine.buffer.size)
                        currentWriter?.write(preBuffer)
                    } catch (_: Exception) { }
                    writerSetupPending = false
                }

                RecordingEffect.CloseClip -> {
                    val clipId = activeClipId
                    if (clipId == null) {
                        Log.w(TAG, "CloseClip: activeClipId is null")
                        clipStartTime = null
                        return@forEach
                    }
                    val duration = clipStartTime?.let {
                        Clock.System.now().toEpochMilliseconds() - it.toEpochMilliseconds()
                    } ?: 0
                    Log.i(TAG, "CloseClip: clipId=$clipId duration=$duration")
                    try {
                        audioClipRepository.complete(clipId, duration, ClipStatus.COMPLETED)
                        Log.i(TAG, "CloseClip: DB complete succeeded")
                    } catch (e: Exception) {
                        Log.e(TAG, "CloseClip: DB complete failed", e)
                    }
                    activeClipId = null
                    clipStartTime = null
                }

                RecordingEffect.StopWriter -> {
                    try {
                        currentWriter?.close()
                    } catch (_: Exception) { }
                    currentWriter = null
                }

                RecordingEffect.RecoverPending -> {}

                RecordingEffect.NotifyUi -> {
                    updateNotification()
                }
            }
        }
    }

    private fun clipPath(clipId: Uuid): String {
        return File(getFilesDir(), "clips/$clipId.wav").absolutePath
    }

    companion object {
        private const val TAG = "CommandProcessor"
    }
}
