package org.incrementalemom.timer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.StateFlow
import org.incrementalemom.startTimerService
import org.incrementalemom.stopTimerService

class FlowTimerViewModel(
    private val appPrefs: AppTimerPreferences,
    private val alertPlayer: AlertPlayer,
    val backPressHandler: BackPressHandler,
    private val sessionRepository: SessionRepository,
) : ViewModel() {

    private val engine = TimerEngine(alertPlayer, viewModelScope)
    val state: StateFlow<TimerState> = engine.state
    val durationMinutes: Int get() = engine.durationMinutes
    val countInSeconds: Int get() = engine.countInSeconds
    var activeWarnings: Set<Int> by mutableStateOf(appPrefs.warnings)
        private set

    var soundEnabled: Boolean by mutableStateOf(appPrefs.soundEnabled)
        private set
    var hapticEnabled: Boolean by mutableStateOf(appPrefs.hapticEnabled)
        private set

    var keepScreenOn: Boolean by mutableStateOf(appPrefs.keepScreenOn)
        private set

    var themeMode: ThemeMode by mutableStateOf(appPrefs.themeMode)
        private set

    var sessions: List<org.incrementalemom.db.EmomSession> by mutableStateOf(emptyList())
        private set

    var scheduleConfig: DensityConfig by mutableStateOf(appPrefs.scheduleConfig)
        private set

    var currentSessionIndex: Int by mutableStateOf(appPrefs.currentSessionIndex)
        private set

    private var lastRunningRoundCount: Int = 0
    private var activeSessionIndex: Int = -1

    init {
        engine.setDuration(appPrefs.durationMinutes)
        engine.setCountIn(appPrefs.countInSeconds)
        engine.setWarnings(appPrefs.warnings)
        engine.setSoundEnabled(appPrefs.soundEnabled)
        engine.setHapticEnabled(appPrefs.hapticEnabled)
        activeWarnings = appPrefs.warnings
        soundEnabled = appPrefs.soundEnabled
        hapticEnabled = appPrefs.hapticEnabled
        keepScreenOn = appPrefs.keepScreenOn
        themeMode = appPrefs.themeMode

        viewModelScope.launch {
            engine.state.collect { s ->
                when (s) {
                    is TimerState.Starting, is TimerState.Running -> startTimerService()
                    is TimerState.Finished, is TimerState.Idle -> stopTimerService()
                    else -> {}
                }
                if (s is TimerState.Running) {
                    lastRunningRoundCount = s.currentRound
                }
                if (s is TimerState.Finished && lastRunningRoundCount > 0) {
                    saveCurrentSession()
                    if (activeSessionIndex >= 0) {
                        advanceSession()
                    }
                }
            }
        }
    }

    private fun saveCurrentSession() {
        if (lastRunningRoundCount == 0) return
        sessionRepository.save(
            durationMinutes = engine.durationMinutes,
            roundsCompleted = lastRunningRoundCount,
            countInSeconds = engine.countInSeconds,
            warnings = engine.activeWarnings,
            soundEnabled = engine.soundEnabled,
            hapticEnabled = engine.hapticEnabled,
            roundDuration = engine.roundDuration
        )
        lastRunningRoundCount = 0
    }

    private fun advanceSession() {
        val config = scheduleConfig
        val intervals = config.sessionIntervals
        if (activeSessionIndex < intervals.lastIndex) {
            currentSessionIndex = activeSessionIndex + 1
            appPrefs.currentSessionIndex = currentSessionIndex
        }
        activeSessionIndex = -1
    }

    fun loadSessions() {
        sessions = sessionRepository.getAll()
    }

    fun setTheme(mode: ThemeMode) {
        themeMode = mode
        appPrefs.themeMode = mode
    }

    fun setDuration(minutes: Int) {
        engine.setDuration(minutes)
        appPrefs.durationMinutes = engine.durationMinutes
    }

    fun setCountIn(seconds: Int) {
        engine.setCountIn(seconds)
        appPrefs.countInSeconds = engine.countInSeconds
    }

    fun toggleWarning(seconds: Int) {
        activeWarnings = if (seconds in activeWarnings) {
            activeWarnings - seconds
        } else {
            activeWarnings + seconds
        }
        engine.setWarnings(activeWarnings)
        appPrefs.warnings = activeWarnings
    }

    fun toggleSound() {
        soundEnabled = !soundEnabled
        engine.setSoundEnabled(soundEnabled)
        appPrefs.soundEnabled = soundEnabled
    }

    fun toggleHaptic() {
        hapticEnabled = !hapticEnabled
        engine.setHapticEnabled(hapticEnabled)
        appPrefs.hapticEnabled = hapticEnabled
    }

    fun toggleKeepScreenOn() {
        keepScreenOn = !keepScreenOn
        appPrefs.keepScreenOn = keepScreenOn
    }

    fun updateScheduleConfig(config: DensityConfig) {
        scheduleConfig = config
        appPrefs.scheduleStart = config.startDuration
        appPrefs.scheduleEnd = config.endDuration
        appPrefs.scheduleDecrement = config.decrement
        if (currentSessionIndex >= config.totalSessions) {
            currentSessionIndex = 0
            appPrefs.currentSessionIndex = 0
        }
    }

    fun startSession(sessionIndex: Int) {
        val config = scheduleConfig
        val intervals = config.sessionIntervals
        if (sessionIndex !in intervals.indices) return

        activeSessionIndex = sessionIndex
        engine.setRoundDuration(intervals[sessionIndex])
        engine.setDuration(appPrefs.durationMinutes)
        engine.start()
    }

    fun start() = engine.start()
    fun addExtraRound() = engine.addExtraRound()
    fun reset() {
        saveCurrentSession()
        engine.reset()
    }
}
