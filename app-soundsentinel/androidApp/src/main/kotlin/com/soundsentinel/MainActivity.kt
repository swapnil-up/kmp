@file:OptIn(kotlin.uuid.ExperimentalUuidApi::class)
package com.soundsentinel

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import com.soundsentinel.core.engine.RecordingEngine
import com.soundsentinel.data.repository.AudioClipRepository
import com.soundsentinel.data.repository.SessionRepository
import com.soundsentinel.service.SoundSentinelService
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.delay
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class MainActivity : ComponentActivity(), KoinComponent {

    private val engine: RecordingEngine by inject()
    private val sessionRepository: SessionRepository by inject()
    private val audioClipRepository: AudioClipRepository by inject()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            var uiState by remember { mutableStateOf(SoundSentinelUiState()) }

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

                    uiState = SoundSentinelUiState(
                        currentState = engine.currentState,
                        hasAudioPermission = hasAudio,
                        hasNotificationPermission = hasNotification,
                        sessions = uiState.sessions,
                        clips = uiState.clips,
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
                    permissionLauncher.launch(permissions.toTypedArray())
                },
            )
        }
    }
}
