package com.stridezen.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stridezen.analytics.GpxExporter
import com.stridezen.presentation.SessionPhase
import com.stridezen.presentation.TrackedRunUiState
import com.stridezen.service.ServiceStateHolder
import com.stridezen.service.StrideZenForegroundService
import com.stridezen.utils.CsvGpxBridge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

class StrideZenViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(TrackedRunUiState())
    val uiState: StateFlow<TrackedRunUiState> = _uiState.asStateFlow()

    private var lastLogFile: File? = null

    init {
        viewModelScope.launch {
            ServiceStateHolder.state.collect { snapshot ->
                snapshot.logFilePath?.let { lastLogFile = File(it) }
                _uiState.update { current ->
                    current.copy(
                        currentSpm = snapshot.currentSpm,
                        targetSpm = snapshot.targetCadence.toInt(),
                        isBelowTarget = snapshot.isBelowTarget,
                        currentPhase = snapshot.sessionPhase,
                        averageCadence = if (snapshot.sessionPhase == SessionPhase.SUMMARY)
                            snapshot.averageCadence else current.averageCadence,
                        elapsedSeconds = snapshot.elapsedMs / 1000,
                        sampleCount = snapshot.sampleCount,
                        currentMagnitude = snapshot.currentMagnitude
                    )
                }
            }
        }
    }

    fun startRun(targetSpm: Int) {
        _uiState.update {
            it.copy(targetSpm = targetSpm, currentPhase = SessionPhase.TRACKING, elapsedSeconds = 0)
        }
    }

    fun updateSpm(spm: Int, isBelowTarget: Boolean) {
        _uiState.update { it.copy(currentSpm = spm, isBelowTarget = isBelowTarget) }
    }

    fun stopRun() {
        _uiState.update { it.copy(currentPhase = SessionPhase.SUMMARY) }
    }

    fun discardRun() {
        lastLogFile?.delete()
        ServiceStateHolder.reset()
        _uiState.update { TrackedRunUiState() }
        getApplication<Application>().startService(
            Intent(getApplication(), StrideZenForegroundService::class.java).apply {
                action = StrideZenForegroundService.ACTION_DISCARD
            }
        )
    }

    fun gpxDataString(): String? {
        val file = lastLogFile ?: return null
        val points = CsvGpxBridge.parseCsvToGpxPoints(file)
        return GpxExporter.build(points)
    }
}
