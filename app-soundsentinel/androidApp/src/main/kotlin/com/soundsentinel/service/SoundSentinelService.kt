@file:OptIn(kotlin.uuid.ExperimentalUuidApi::class)
package com.soundsentinel.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import com.soundsentinel.core.AudioClip
import com.soundsentinel.core.AudioFormat
import com.soundsentinel.core.ClipStatus
import com.soundsentinel.core.RecordingEffect
import com.soundsentinel.core.RecordingState
import com.soundsentinel.core.Session
import com.soundsentinel.core.SessionMode
import com.soundsentinel.core.SessionStatus
import com.soundsentinel.core.engine.RecordingEngine
import com.soundsentinel.data.repository.AudioClipRepository
import com.soundsentinel.data.repository.SessionRepository
import com.soundsentinel.platform.AudioRecorder
import com.soundsentinel.platform.WavFileWriter
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlin.uuid.Uuid
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class SoundSentinelService : Service(), KoinComponent {

    private val engine: RecordingEngine by inject()
    private val audioRecorder: AudioRecorder by inject()
    private val sessionRepository: SessionRepository by inject()
    private val audioClipRepository: AudioClipRepository by inject()

    private var serviceScope: CoroutineScope? = null
    private var currentWriter: WavFileWriter? = null
    private var clipStartTime: Instant? = null
    private var currentSessionId: Uuid? = null
    private var activeClipId: Uuid? = null

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start(intent)
            ACTION_STOP -> stop()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun start(intent: Intent) {
        val sessionIdString = intent.getStringExtra(EXTRA_SESSION_ID)
        val sessionId = if (sessionIdString != null) {
            Uuid.parse(sessionIdString)
        } else {
            Log.w(TAG, "start: no EXTRA_SESSION_ID, generating new one")
            Uuid.random()
        }
        currentSessionId = sessionId
        engine.start(sessionId)
        Log.i(TAG, "start: engine state=${engine.currentState}")
        try {
            audioRecorder.start()
            Log.i(TAG, "start: AudioRecorder started successfully")
        } catch (e: Exception) {
            Log.e(TAG, "start: AudioRecorder failed", e)
        }

        serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        serviceScope?.launch {
            try {
                sessionRepository.create(
                    Session(
                        id = sessionId,
                        startTime = Clock.System.now(),
                        endTime = null,
                        status = SessionStatus.ACTIVE,
                        label = "",
                        mode = SessionMode.AUTO,
                    )
                )
                Log.i(TAG, "start: session created $sessionId")
            } catch (e: Exception) {
                Log.e(TAG, "start: session create failed", e)
            }
        }
        serviceScope?.launch { audioLoop() }

        updateNotification()
    }

    private suspend fun audioLoop() {
        var frameCount = 0
        while (true) {
            try {
                val frame = audioRecorder.read()
                if (frame == null) {
                    if (frameCount % 50 == 0) Log.w(TAG, "audioLoop: null frame (frameCount=$frameCount)")
                    delay(10)
                    continue
                }

                frameCount++
                val level = com.soundsentinel.core.audio.SignalAnalyzer.level(frame)
                if (frameCount <= 5 || frameCount % 50 == 0) {
                    Log.i(TAG, "audioLoop: frame=$frameCount size=${frame.size} level=$level trigger=${engine.detector.isTriggered} state=${engine.currentState}")
                }

                val nowMs = Clock.System.now().toEpochMilliseconds()
                val effects = engine.processFrame(frame, nowMs)

                if (effects.isNotEmpty()) {
                    Log.i(TAG, "audioLoop: effects=$effects")
                }

                currentWriter?.write(frame)
                handleEffects(effects)
            } catch (e: Exception) {
                Log.e(TAG, "audioLoop: error", e)
                delay(100)
            }
        }
    }

    private suspend fun handleEffects(effects: List<RecordingEffect>) {
        effects.forEach { effect ->
            when (effect) {
                RecordingEffect.StartSession -> {
                    withContext(Dispatchers.Main) { updateNotification() }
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
                    val state = engine.currentState
                    if (state !is RecordingState.Recording) return@forEach
                    try {
                        val dir = File(filesDir, "clips").apply { mkdirs() }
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
                    withContext(Dispatchers.Main) { updateNotification() }
                }
            }
        }
    }

    private fun stop() {
        serviceScope?.cancel()
        engine.stop()
        audioRecorder.stop()
        currentWriter?.cancel()
        currentWriter = null
        clipStartTime = null
        activeClipId = null
        currentSessionId = null
        engine.reset()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateNotification() {
        val state = engine.currentState
        val text = when (state) {
            is RecordingState.Monitoring -> "Monitoring microphone..."
            is RecordingState.Recording -> "Recording audio..."
            is RecordingState.Trailing -> "Finishing recording..."
            else -> "Sound Sentinel"
        }
        val notification = NotificationHelper.buildNotification(this, "Sound Sentinel", text)
        startForeground(NotificationHelper.NOTIFICATION_ID, notification)
    }

    private fun clipPath(clipId: Uuid): String {
        return File(filesDir, "clips/$clipId.wav").absolutePath
    }

    companion object {
        const val TAG = "SoundSentinelSvc"
        const val ACTION_START = "com.soundsentinel.action.START"
        const val ACTION_STOP = "com.soundsentinel.action.STOP"
        const val EXTRA_SESSION_ID = "com.soundsentinel.extra.SESSION_ID"
    }
}
