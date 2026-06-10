package com.soundsentinel.ui

import com.soundsentinel.core.ClipStatus
import com.soundsentinel.core.engine.RecordingEngine
import com.soundsentinel.data.repository.AudioClipRepository
import com.soundsentinel.data.repository.SessionRepository
import com.soundsentinel.platform.UiStateProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class UiStateController(
    private val engine: RecordingEngine,
    private val sessionRepository: SessionRepository,
    private val audioClipRepository: AudioClipRepository,
    private val uiStateProvider: UiStateProvider,
) {
    private val _uiState = MutableStateFlow(SoundSentinelUiState())
    val uiState: StateFlow<SoundSentinelUiState> = _uiState.asStateFlow()

    fun start(scope: CoroutineScope) {
        scope.launch { pollEngineAndPlatform() }
        scope.launch { pollData() }
    }

    private suspend fun pollEngineAndPlatform() {
        while (true) {
            _uiState.update { current ->
                SoundSentinelUiState(
                    currentState = engine.currentState,
                    hasAudioPermission = uiStateProvider.hasAudioPermission,
                    hasNotificationPermission = uiStateProvider.hasNotificationPermission,
                    sessions = current.sessions,
                    clips = current.clips,
                    signalLevel = engine.detector.smoothedLevel,
                    rawLevel = engine.rawLevel,
                    triggerThreshold = engine.detector.triggerThreshold,
                    releaseThreshold = engine.detector.releaseThreshold,
                    isTriggered = engine.detector.isTriggered,
                    showSettings = current.showSettings,
                    showDebug = current.showDebug,
                    settings = engine.settings,
                    playingClipId = current.playingClipId,
                    isPlaying = uiStateProvider.isPlaying,
                    playbackPosition = uiStateProvider.playbackPosition,
                    playbackDuration = uiStateProvider.playbackDuration,
                )
            }
            delay(200)
        }
    }

    suspend fun pollDataOnce() {
        val sessions = try { sessionRepository.getAll() } catch (_: Exception) { emptyList() }
        val clips = try { audioClipRepository.getByStatus(ClipStatus.COMPLETED) } catch (_: Exception) { emptyList() }
        _uiState.update { it.copy(sessions = sessions, clips = clips) }
    }

    private suspend fun pollData() {
        var pollCount = 0
        while (true) {
            pollDataOnce()
            pollCount++
            @Suppress("KotlinLogging")
            if (pollCount <= 3 || pollCount % 10 == 0) {
                println("SoundSentinelUI poll #$pollCount: ${_uiState.value.sessions.size} sessions, ${_uiState.value.clips.size} clips")
            }
            delay(3000)
        }
    }
}
