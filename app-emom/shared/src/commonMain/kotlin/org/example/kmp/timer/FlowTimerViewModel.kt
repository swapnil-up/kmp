package org.example.kmp.timer

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.russhwolf.settings.Settings
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.example.kmp.playSound
import org.example.kmp.stopAllSounds
import org.example.kmp.triggerHaptic

enum class ThemeMode { System, Light, Dark }

class FlowTimerViewModel : ViewModel() {

    companion object {
        var currentViewModel: FlowTimerViewModel? = null
    }

    private val settings = Settings()
    private val _state = MutableStateFlow<TimerState>(TimerState.Idle)
    val state: StateFlow<TimerState> = _state.asStateFlow()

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

    var durationMinutes: Int = 10
        private set

    private var timerJob: Job? = null
    private var runningSeconds: Long = 0L
    private var totalDurationSeconds: Long = 0L

    private val finishMessages = listOf(
        "You crushed it!",
        "Good job!",
        "Solid work!",
        "Nice one!",
        "Way to go!",
        "You killed it!"
    )

    fun setDuration(minutes: Int) {
        if (_state.value !is TimerState.Idle) return
        durationMinutes = minutes.coerceIn(1, 99)
    }

    private fun numSound(n: Int) = when (n) {
        1 -> "one"
        2 -> "two"
        3 -> "three"
        else -> n.toString()
    }

    fun start() {
        if (_state.value !is TimerState.Idle) return
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            for (i in 3 downTo 1) {
                triggerHaptic()
                playSound(numSound(i))
                _state.value = TimerState.Starting(count = i)
                delay(1000L)
            }
            runTimer()
        }
    }

    private suspend fun runTimer() {
        runningSeconds = durationMinutes * 60L
        totalDurationSeconds = runningSeconds

        while (runningSeconds > 0) {
            val alertStep = getAlertStep(runningSeconds)
            _state.value = TimerState.Running(
                totalSecondsRemaining = runningSeconds,
                totalDurationSeconds = totalDurationSeconds,
                alertStep = alertStep
            )

            when (alertStep) {
                3, 2, 1 -> {
                    triggerHaptic()
                    playSound(numSound(alertStep))
                }
                0 -> {
                    if (runningSeconds < totalDurationSeconds) {
                        triggerHaptic()
                    }
                    playSound("go")
                }
            }

            delay(1000L)
            runningSeconds--
        }

        triggerHaptic()
        playSound("done")
        delay(300L)
        _state.value = TimerState.Finished(
            message = finishMessages.random()
        )
    }

    fun addExtraRound() {
        val current = _state.value as? TimerState.Running ?: return
        runningSeconds += 60L
        totalDurationSeconds += 60L
        _state.value = current.copy(
            totalSecondsRemaining = runningSeconds,
            totalDurationSeconds = totalDurationSeconds
        )
    }

    private fun getAlertStep(totalSeconds: Long): Int? {
        if (totalSeconds <= 0) return null
        val secsInMinute = totalSeconds % 60
        return when (secsInMinute) {
            3L -> 3
            2L -> 2
            1L -> 1
            0L -> 0
            else -> null
        }
    }

    fun reset() {
        timerJob?.cancel()
        timerJob = null
        stopAllSounds()
        _state.value = TimerState.Idle
    }
}
