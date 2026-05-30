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

    private val settings = Settings()
    var themeMode: ThemeMode by mutableStateOf(
        ThemeMode.valueOf(settings.getString("theme_mode", ThemeMode.System.name))
    )
        private set

    fun toggleTheme() {
        themeMode = when (themeMode) {
            ThemeMode.System -> ThemeMode.Light
            ThemeMode.Light -> ThemeMode.Dark
            ThemeMode.Dark -> ThemeMode.System
        }
        settings.putString("theme_mode", themeMode.name)
    }

    fun setDuration(minutes: Int) = engine.setDuration(minutes)
    fun start() = engine.start()
    fun addExtraRound() = engine.addExtraRound()
    fun reset() = engine.reset()
}
