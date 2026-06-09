package com.localscribe.features.recording

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localscribe.clock.Clock
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.TimeMark

class RecordingViewModel(
    private val recorder: Recorder,
    private val clock: Clock,
) : ViewModel() {

    private val _state = MutableStateFlow(RecordingUiState())
    val state: StateFlow<RecordingUiState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var segmentStartMark: TimeMark? = null
    private var recordedDurationMs: Long = 0L

    fun start() {
        try {
            val filePath = recorder.start()
            recordedDurationMs = 0L
            segmentStartMark = clock.markNow()
            _state.update { it.copy(status = RecordingStatus.Recording, filePath = filePath) }
            startTimer()
        } catch (e: Exception) {
            _state.update { it.copy(error = "Failed to start recording: ${e.message}") }
        }
    }

    fun pause() {
        segmentStartMark?.let { mark ->
            recordedDurationMs += mark.elapsedNow().inWholeMilliseconds
        }
        segmentStartMark = null
        recorder.pause()
        timerJob?.cancel()
        _state.update { it.copy(status = RecordingStatus.Paused) }
    }

    fun resume() {
        segmentStartMark = clock.markNow()
        recorder.resume()
        _state.update { it.copy(status = RecordingStatus.Recording) }
        startTimer()
    }

    fun stop() {
        segmentStartMark?.let { mark ->
            recordedDurationMs += mark.elapsedNow().inWholeMilliseconds
        }
        segmentStartMark = null
        timerJob?.cancel()
        recorder.stop()
        val filePath = _state.value.filePath
        _state.update { it.copy(status = RecordingStatus.Stopped, elapsedTimeMs = recordedDurationMs) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    private fun currentElapsedMs(): Long {
        val mark = segmentStartMark ?: return recordedDurationMs
        return recordedDurationMs + mark.elapsedNow().inWholeMilliseconds
    }

    private fun startTimer() {
        timerJob = viewModelScope.launch {
            while (true) {
                delay(100)
                _state.update { it.copy(elapsedTimeMs = currentElapsedMs()) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        recorder.release()
    }
}
