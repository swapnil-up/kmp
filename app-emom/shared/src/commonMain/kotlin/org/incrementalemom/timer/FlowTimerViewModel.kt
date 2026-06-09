package org.incrementalemom.timer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.StateFlow
import com.kmp.preferences.createPreferences
import com.kmp.preferences.Preferences
import com.kmp.database.createSqlDriver
import org.incrementalemom.db.ProudUtilityDatabase
import org.incrementalemom.startTimerService
import org.incrementalemom.stopTimerService

class FlowTimerViewModel : ViewModel() {

    companion object {
        var prefs: Preferences = createPreferences("emom")
        var alertPlayer: AlertPlayer = DefaultAlertPlayer
        var backPressHandler: BackPressHandler = DefaultBackPressHandler
        var sessionRepository: SessionRepository = SessionRepository(createSqlDriver(ProudUtilityDatabase.Schema, "proudutility.db"))
    }

    private val appPrefs = AppTimerPreferences(prefs)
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

    private var lastRunningRoundCount: Int = 0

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
            hapticEnabled = engine.hapticEnabled
        )
        lastRunningRoundCount = 0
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

    fun start() = engine.start()
    fun addExtraRound() = engine.addExtraRound()
    fun reset() {
        saveCurrentSession()
        engine.reset()
    }
}
