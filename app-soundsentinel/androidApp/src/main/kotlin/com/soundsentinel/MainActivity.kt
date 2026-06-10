@file:OptIn(kotlin.uuid.ExperimentalUuidApi::class)
package com.soundsentinel

import android.Manifest
import android.content.Intent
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import com.kmp.engine.audio.AudioClip
import com.kmp.engine.audio.RecordingEngine
import com.kmp.engine.audio.RecordingState
import com.soundsentinel.data.repository.AppSettingsRepository
import com.soundsentinel.platform.Exporter
import com.soundsentinel.platform.WavPlayer
import com.soundsentinel.service.SoundSentinelService
import com.soundsentinel.ui.UiStateController
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class MainActivity : ComponentActivity(), KoinComponent {
    companion object { private const val TAG = "SoundSentinel" }

    private val controller: UiStateController by inject()
    private val engine: RecordingEngine by inject()
    private val settingsRepo: AppSettingsRepository by inject()
    private val wavPlayer: WavPlayer by inject()
    private val exporter: Exporter by inject()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        controller.start(lifecycleScope)

        setContent {
            val controllerState by controller.uiState.collectAsState()
            var showSettings by remember { mutableStateOf(false) }
            var showDebug by remember { mutableStateOf(false) }
            var playingClipId by remember { mutableStateOf<Uuid?>(null) }

            LaunchedEffect(Unit) {
                val saved = settingsRepo.load()
                engine.updateSettings(saved)
            }

            val uiState = controllerState.copy(
                showSettings = showSettings,
                showDebug = showDebug,
                playingClipId = playingClipId,
            )

            App(
                uiState = uiState,
                onStartService = {
                    if (controllerState.currentState is RecordingState.Off) {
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
                    permissionLauncher.launch(permissions.toTypedArray())
                },
                onToggleSettings = {
                    showSettings = !showSettings
                },
                onToggleDebug = {
                    showDebug = !showDebug
                },
                onUpdateSettings = { newSettings ->
                    engine.updateSettings(newSettings)
                    lifecycleScope.launch {
                        settingsRepo.save(newSettings)
                    }
                },
                onPlayClip = { clip ->
                    wavPlayer.play(clip.path)
                    playingClipId = clip.id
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
