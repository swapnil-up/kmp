package org.example.kmp.timer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.StateFlow

class FlowTimerViewModel : ViewModel() {

    companion object {
        var alertPlayer: AlertPlayer = DefaultAlertPlayer
        var preferences: TimerPreferences = SettingsTimerPreferences()
        var backPressHandler: BackPressHandler = DefaultBackPressHandler
    }

    private val engine = TimerEngine(alertPlayer, viewModelScope)
    val state: StateFlow<TimerState> = engine.state
    val durationMinutes: Int get() = engine.durationMinutes
    val countInSeconds: Int get() = engine.countInSeconds
    var activeWarnings: Set<Int> by mutableStateOf(setOf(5))
        private set

    var soundEnabled: Boolean by mutableStateOf(true)
        private set
    var hapticEnabled: Boolean by mutableStateOf(true)
        private set

    var themeMode: ThemeMode by mutableStateOf(ThemeMode.System)
        private set

    init {
        engine.setDuration(preferences.durationMinutes)
        engine.setCountIn(preferences.countInSeconds)
        engine.setWarnings(preferences.warnings)
        engine.setSoundEnabled(preferences.soundEnabled)
        engine.setHapticEnabled(preferences.hapticEnabled)
        activeWarnings = preferences.warnings
        soundEnabled = preferences.soundEnabled
        hapticEnabled = preferences.hapticEnabled
        themeMode = preferences.themeMode
    }

    fun setTheme(mode: ThemeMode) {
        themeMode = mode
        preferences.themeMode = mode
    }

    fun setDuration(minutes: Int) {
        engine.setDuration(minutes)
        preferences.durationMinutes = engine.durationMinutes
    }

    fun setCountIn(seconds: Int) {
        engine.setCountIn(seconds)
        preferences.countInSeconds = engine.countInSeconds
    }

    fun toggleWarning(seconds: Int) {
        activeWarnings = if (seconds in activeWarnings) {
            activeWarnings - seconds
        } else {
            activeWarnings + seconds
        }
        engine.setWarnings(activeWarnings)
        preferences.warnings = activeWarnings
    }

    fun toggleSound() {
        soundEnabled = !soundEnabled
        engine.setSoundEnabled(soundEnabled)
        preferences.soundEnabled = soundEnabled
    }

    fun toggleHaptic() {
        hapticEnabled = !hapticEnabled
        engine.setHapticEnabled(hapticEnabled)
        preferences.hapticEnabled = hapticEnabled
    }

    fun start() = engine.start()
    fun addExtraRound() = engine.addExtraRound()
    fun reset() = engine.reset()
}
