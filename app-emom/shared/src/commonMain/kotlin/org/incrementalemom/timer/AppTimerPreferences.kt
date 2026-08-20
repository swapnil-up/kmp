package org.incrementalemom.timer

import com.kmp.preferences.Preferences
import com.kmp.preferences.booleanPref
import com.kmp.preferences.enumPref
import com.kmp.preferences.intPref

class AppTimerPreferences(private val prefs: Preferences) {
    var durationMinutes by intPref(prefs, DURATION, 10)
    var countInSeconds by intPref(prefs, COUNT_IN, 5)
    var soundEnabled by booleanPref(prefs, SOUND, true)
    var hapticEnabled by booleanPref(prefs, HAPTIC, true)
    var keepScreenOn by booleanPref(prefs, KEEP_SCREEN_ON, true)
    var themeMode by enumPref(prefs, THEME, ThemeMode.System)

    var warnings: Set<Int>
        get() = prefs.getString(WARNINGS, "5")
            .split(",")
            .mapNotNull { it.toIntOrNull() }
            .toSet()
        set(value) = prefs.putString(WARNINGS, value.joinToString(","))

    var currentSessionIndex by intPref(prefs, CURRENT_SESSION, 0)

    var scheduleStart by intPref(prefs, SCHEDULE_START, 60)
    var scheduleEnd by intPref(prefs, SCHEDULE_END, 30)
    var scheduleDecrement by intPref(prefs, SCHEDULE_DECREMENT, 3)

    val scheduleConfig: DensityConfig
        get() = DensityConfig(
            startDuration = scheduleStart,
            endDuration = scheduleEnd,
            decrement = scheduleDecrement
        )

    private companion object {
        const val DURATION = "duration"
        const val COUNT_IN = "count_in"
        const val WARNINGS = "warnings"
        const val SOUND = "sound_enabled"
        const val HAPTIC = "haptic_enabled"
        const val KEEP_SCREEN_ON = "keep_screen_on"
        const val THEME = "theme_mode"
        const val CURRENT_SESSION = "current_session"
        const val SCHEDULE_START = "schedule_start"
        const val SCHEDULE_END = "schedule_end"
        const val SCHEDULE_DECREMENT = "schedule_decrement"
    }
}
