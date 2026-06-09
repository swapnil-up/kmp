@file:OptIn(kotlin.uuid.ExperimentalUuidApi::class)
package com.soundsentinel

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.soundsentinel.core.AudioClip
import com.soundsentinel.core.ClipStatus
import com.soundsentinel.core.RecordingState
import com.soundsentinel.core.Session
import com.soundsentinel.core.Settings
import com.soundsentinel.ui.SoundSentinelUiState
import com.soundsentinel.core.engine.RecordingEngine
import com.soundsentinel.data.repository.AudioClipRepository
import com.soundsentinel.data.repository.SessionRepository
import com.soundsentinel.data.repository.SettingsRepository
import com.soundsentinel.platform.Exporter
import com.soundsentinel.platform.WavPlayer
import com.soundsentinel.service.SoundSentinelService
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class MainActivity : ComponentActivity(), KoinComponent {
    companion object { private const val TAG = "SoundSentinel" }

    private val engine: RecordingEngine by inject()
    private val sessionRepository: SessionRepository by inject()
    private val audioClipRepository: AudioClipRepository by inject()
    private val settingsRepository: SettingsRepository by inject()
    private val wavPlayer: WavPlayer by inject()
    private val exporter: Exporter by inject()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            var uiState by remember { mutableStateOf(SoundSentinelUiState()) }

            LaunchedEffect(Unit) {
                val saved = settingsRepository.load()
                engine.updateSettings(saved)
            }

            LaunchedEffect(Unit) {
                while (true) {
                    val hasAudio = ContextCompat.checkSelfPermission(
                        this@MainActivity, Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    val hasNotification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        ContextCompat.checkSelfPermission(
                            this@MainActivity, Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                    } else true

                    val currentPath = wavPlayer.currentPath
                    uiState = SoundSentinelUiState(
                        currentState = engine.currentState,
                        hasAudioPermission = hasAudio,
                        hasNotificationPermission = hasNotification,
                        sessions = uiState.sessions,
                        clips = uiState.clips,
                        signalLevel = engine.detector.smoothedLevel,
                        rawLevel = engine.rawLevel,
                        triggerThreshold = engine.detector.triggerThreshold,
                        releaseThreshold = engine.detector.releaseThreshold,
                        isTriggered = engine.detector.isTriggered,
                        showSettings = uiState.showSettings,
                        showDebug = uiState.showDebug,
                        settings = engine.settings,
                        playingClipId = uiState.playingClipId,
                        isPlaying = wavPlayer.isPlaying,
                        playbackPosition = wavPlayer.currentPosition,
                        playbackDuration = wavPlayer.duration,
                    )
                    delay(200)
                }
            }

            LaunchedEffect(Unit) {
                var pollCount = 0
                while (true) {
                    pollCount++
                    val sessions = try { sessionRepository.getAll() } catch (e: Exception) { Log.w("SoundSentinelUI", "sessions poll failed", e); emptyList() }
                    val clips = try { audioClipRepository.getByStatus(ClipStatus.COMPLETED) } catch (e: Exception) { Log.w("SoundSentinelUI", "clips poll failed", e); emptyList() }
                    if (pollCount <= 3 || pollCount % 10 == 0) {
                        Log.i("SoundSentinelUI", "poll #$pollCount: ${sessions.size} sessions, ${clips.size} clips")
                    }
                    uiState = uiState.copy(sessions = sessions, clips = clips)
                    delay(3000)
                }
            }

            App(
                uiState = uiState,
                onStartService = {
                    if (engine.currentState is RecordingState.Off) {
                        @OptIn(ExperimentalUuidApi::class)
                        val sid = Uuid.random()
                        engine.start(sid)
                        Intent(this@MainActivity, SoundSentinelService::class.java).apply {
                            action = SoundSentinelService.ACTION_START
                            putExtra(SoundSentinelService.EXTRA_SESSION_ID, sid.toString())
                            startForegroundService(this)
                        }
                    }
                },
                onStopService = {
                    Intent(this@MainActivity, SoundSentinelService::class.java).apply {
                        action = SoundSentinelService.ACTION_STOP
                        startService(this)
                    }
                    engine.stop()
                },
                onRequestPermissions = {
                    val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissions.add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onToggleSettings = {
                    uiState = uiState.copy(showSettings = !uiState.showSettings)
                },
                onToggleDebug = {
                    uiState = uiState.copy(showDebug = !uiState.showDebug)
                },
                onUpdateSettings = { newSettings ->
                    engine.updateSettings(newSettings)
                    uiState = uiState.copy(settings = engine.settings)
                    this@MainActivity.lifecycleScope.launch {
                        settingsRepository.save(newSettings)
                    }
                },
                onPlayClip = { clip ->
                    wavPlayer.play(clip.path)
                    uiState = uiState.copy(playingClipId = clip.id)
                },
                onTogglePlayback = {
                    wavPlayer.toggle()
                },
                onSeekPlayback = { pos ->
                    wavPlayer.seek(pos)
                },
                onShareClip = { clip ->
                    if (!exporter.shareClip(clip.path)) {
                        Log.w(TAG, "shareClip: file not found ${clip.path}")
                        Toast.makeText(this@MainActivity, "Recording file not found", Toast.LENGTH_SHORT).show()
                    }
                },
                onMergeSession = { clips ->
                    val paths = clips.map { it.path }
                    val sessionId = clips.first().sessionId.toString().take(8)
                    if (!exporter.shareMergedSession(paths, sessionId)) {
                        Log.w(TAG, "shareMergedSession: merge failed")
                        Toast.makeText(this@MainActivity, "Merge or share failed", Toast.LENGTH_SHORT).show()
                    }
                },
            )
        }
    }
}
