@file:OptIn(kotlin.uuid.ExperimentalUuidApi::class)
package com.soundsentinel.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import com.kmp.engine.audio.RecordingEffect
import com.kmp.engine.audio.RecordingState
import com.kmp.engine.audio.Session
import com.kmp.engine.audio.SessionMode
import com.kmp.engine.audio.SessionStatus
import com.kmp.engine.audio.RecordingEngine
import com.kmp.engine.audio.audio.SignalAnalyzer
import com.soundsentinel.data.repository.AudioClipRepository
import com.soundsentinel.data.repository.RecoveryLogRepository
import com.soundsentinel.data.repository.SessionRepository
import com.soundsentinel.platform.AudioRecorder
import com.soundsentinel.platform.RecoveryManager
import com.soundsentinel.platform.StorageManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlin.uuid.Uuid
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class SoundSentinelService : Service(), KoinComponent {

    private val engine: RecordingEngine by inject()
    private val audioRecorder: AudioRecorder by inject()
    private val sessionRepository: SessionRepository by inject()
    private val audioClipRepository: AudioClipRepository by inject()
    private val recoveryLogRepository: RecoveryLogRepository by inject()
    private val storageManager: StorageManager by inject()

    private val trailingBufferManager = TrailingBufferManager()
    private lateinit var commandProcessor: CommandProcessor
    private var serviceScope: CoroutineScope? = null

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)
        commandProcessor = CommandProcessor(
            engine = engine,
            sessionRepository = sessionRepository,
            audioClipRepository = audioClipRepository,
            getFilesDir = { filesDir },
            updateNotification = { updateNotification() },
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start(intent)
            ACTION_STOP -> stop()
            NotificationHelper.ACTION_STOP_CLIP -> forceStopClip()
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
        commandProcessor.currentSessionId = sessionId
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
        serviceScope?.launch {
            val recovery = RecoveryManager(audioClipRepository, recoveryLogRepository)
            val summary = recovery.recoverPendingClips()
            if (summary.totalPending > 0) {
                Log.i(TAG, "start: recovery ${summary.recovered}/${summary.totalPending} clips recovered")
            }
        }
        serviceScope?.launch {
            try {
                val settings = engine.settings
                storageManager.cleanup(settings.storageLimitMb, settings.retentionDays)
            } catch (e: Exception) {
                Log.w(TAG, "start: storage cleanup failed", e)
            }
        }

        serviceScope?.launch { audioLoop() }
        serviceScope?.launch { commandProcessor.effectsProcessor() }

        updateNotification()
    }

    private suspend fun audioLoop() {
        var frameCount = 0
        var notifCount = 0
        while (true) {
            try {
                val frame = audioRecorder.read()
                if (frame == null) {
                    if (frameCount % 50 == 0) Log.w(TAG, "audioLoop: null frame (frameCount=$frameCount)")
                    delay(10)
                    continue
                }

                frameCount++
                val level = SignalAnalyzer.level(frame)
                val det = engine.detector
                if (frameCount <= 5 || frameCount % 10 == 0) {
                    Log.i(TAG, "audioLoop: frame=$frameCount" +
                        " raw=%.4f".format(level) +
                        " smooth=%.4f".format(det.smoothedLevel) +
                        " trigger=%.4f".format(det.triggerThreshold) +
                        " release=%.4f".format(det.releaseThreshold) +
                        " decision=${if (det.isTriggered) "YES" else "NO"}" +
                        " state=${engine.currentState}")
                }

                val nowMs = Clock.System.now().toEpochMilliseconds()
                val effects = engine.processFrame(frame, nowMs)

                if (effects.isNotEmpty()) {
                    Log.i(TAG, "audioLoop: effects=$effects")
                }

                if (engine.currentState is RecordingState.Trailing) {
                    trailingBufferManager.add(frame)
                } else if (engine.currentState is RecordingState.Recording) {
                    trailingBufferManager.flush { frames ->
                        frames.forEach { commandProcessor.currentWriter?.write(it) }
                    }
                    if (!commandProcessor.writerSetupPending) commandProcessor.currentWriter?.write(frame)
                }
                if (effects.isNotEmpty()) {
                    commandProcessor.send(effects)
                }

                notifCount++
                val isRecordingState = engine.currentState is RecordingState.Recording || engine.currentState is RecordingState.Trailing
                if (isRecordingState && notifCount % 10 == 0) {
                    withContext(Dispatchers.Main) { updateNotification() }
                }
            } catch (e: Exception) {
                Log.e(TAG, "audioLoop: error", e)
                delay(100)
            }
        }
    }

    private fun forceStopClip() {
        trailingBufferManager.flush { frames ->
            frames.forEach { commandProcessor.currentWriter?.write(it) }
        }
        commandProcessor.forceStopClip()
    }

    private fun stop() {
        trailingBufferManager.flush { frames ->
            frames.forEach { commandProcessor.currentWriter?.write(it) }
        }
        val effects = engine.stop()
        commandProcessor.handleStopEffects(effects)
        serviceScope?.cancel()
        audioRecorder.stop()
        engine.reset()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateNotification() {
        val state = engine.currentState
        val isRecording = state is RecordingState.Recording || state is RecordingState.Trailing
        val text = when (state) {
            is RecordingState.Monitoring -> "Monitoring microphone..."
            is RecordingState.Recording -> {
                val elapsed = commandProcessor.clipStartTime?.let {
                    Clock.System.now().toEpochMilliseconds() - it.toEpochMilliseconds()
                } ?: 0L
                "Recording... ${NotificationHelper.formatElapsed(elapsed)}"
            }
            is RecordingState.Trailing -> {
                val elapsed = commandProcessor.clipStartTime?.let {
                    Clock.System.now().toEpochMilliseconds() - it.toEpochMilliseconds()
                } ?: 0L
                "Finishing... ${NotificationHelper.formatElapsed(elapsed)}"
            }
            else -> "Sound Sentinel"
        }
        val notification = NotificationHelper.buildNotification(this, "Sound Sentinel", text, isRecording)
        startForeground(NotificationHelper.NOTIFICATION_ID, notification)
    }

    companion object {
        const val TAG = "SoundSentinelSvc"
        const val ACTION_START = "com.soundsentinel.action.START"
        const val ACTION_STOP = "com.soundsentinel.action.STOP"
        const val EXTRA_SESSION_ID = "com.soundsentinel.extra.SESSION_ID"
    }
}
