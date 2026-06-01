package org.example.kmp.timer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.StateFlow

enum class ThemeMode { System, Light, Dark }

class FlowTimerViewModel : ViewModel() {

    companion object {
        var alertPlayer: AlertPlayer = DefaultAlertPlayer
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

    private val settings = Settings()

    init {
        engine.setDuration(settings.getInt("duration", 10))
        engine.setCountIn(settings.getInt("count_in", 5))
        val saved = settings.getString("warnings", "5")
        saved.split(",").mapNotNull { it.toIntOrNull() }.forEach { engine.toggleWarning(it) }
        activeWarnings = engine.activeWarnings
        engine.soundEnabled = settings.getBoolean("sound_enabled", true)
        soundEnabled = engine.soundEnabled
        engine.hapticEnabled = settings.getBoolean("haptic_enabled", true)
        hapticEnabled = engine.hapticEnabled
    }
    var themeMode: ThemeMode by mutableStateOf(
        ThemeMode.valueOf(settings.getString("theme_mode", ThemeMode.System.name))
    )
        private set

    fun setTheme(mode: ThemeMode) {
        themeMode = mode
        settings.putString("theme_mode", themeMode.name)
    }

    fun setDuration(minutes: Int) {
        engine.setDuration(minutes)
        settings.putInt("duration", engine.durationMinutes)
    }
    fun setCountIn(seconds: Int) {
        engine.setCountIn(seconds)
        settings.putInt("count_in", engine.countInSeconds)
    }
    fun toggleWarning(seconds: Int) {
        engine.toggleWarning(seconds)
        activeWarnings = engine.activeWarnings
        settings.putString("warnings", activeWarnings.joinToString(","))
    }
    fun toggleSound() {
        soundEnabled = !soundEnabled
        engine.soundEnabled = soundEnabled
        settings.putBoolean("sound_enabled", soundEnabled)
    }

    fun toggleHaptic() {
        hapticEnabled = !hapticEnabled
        engine.hapticEnabled = hapticEnabled
        settings.putBoolean("haptic_enabled", hapticEnabled)
    }

    fun start() = engine.start()
    fun addExtraRound() = engine.addExtraRound()
    fun reset() = engine.reset()
}
