package com.stridezen.service

import com.stridezen.presentation.SessionPhase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ServiceSnapshot(
    val currentSpm: Int = 0,
    val isBelowTarget: Boolean = false,
    val sessionPhase: SessionPhase = SessionPhase.IDLE,
    val targetCadence: Float = 180f,
    val averageCadence: Float = 0f,
    val elapsedMs: Long = 0L,
    val logFilePath: String? = null,
    val sampleCount: Long = 0,
    val currentMagnitude: Float = 0f
)

object ServiceStateHolder {
    private val _state = MutableStateFlow(ServiceSnapshot())
    val state: StateFlow<ServiceSnapshot> = _state.asStateFlow()

    fun push(snapshot: ServiceSnapshot) {
        _state.value = snapshot
    }

    fun setLogFilePath(path: String) {
        _state.value = _state.value.copy(logFilePath = path)
    }

    fun reset() {
        _state.value = ServiceSnapshot()
    }
}
