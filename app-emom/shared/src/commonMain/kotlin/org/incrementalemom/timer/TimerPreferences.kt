package org.incrementalemom.timer

import com.russhwolf.settings.Settings

interface TimerPreferences {
    var durationMinutes: Int
    var countInSeconds: Int
    var warnings: Set<Int>
    var soundEnabled: Boolean
    var hapticEnabled: Boolean
    var keepScreenOn: Boolean
    var themeMode: ThemeMode
}

class SettingsTimerPreferences(
    private val settings: Settings = Settings()
) : TimerPreferences {
    override var durationMinutes: Int
        get() = settings.getInt(KEY_DURATION, 10)
        set(value) { settings.putInt(KEY_DURATION, value) }

    override var countInSeconds: Int
        get() = settings.getInt(KEY_COUNT_IN, 5)
        set(value) { settings.putInt(KEY_COUNT_IN, value) }

    override var warnings: Set<Int>
        get() = settings.getString(KEY_WARNINGS, "5")
            .split(",")
            .mapNotNull { it.toIntOrNull() }
            .toSet()
        set(value) { settings.putString(KEY_WARNINGS, value.joinToString(",")) }

    override var soundEnabled: Boolean
        get() = settings.getBoolean(KEY_SOUND, true)
        set(value) { settings.putBoolean(KEY_SOUND, value) }

    override var hapticEnabled: Boolean
        get() = settings.getBoolean(KEY_HAPTIC, true)
        set(value) { settings.putBoolean(KEY_HAPTIC, value) }

    override var keepScreenOn: Boolean
        get() = settings.getBoolean(KEY_KEEP_SCREEN_ON, true)
        set(value) { settings.putBoolean(KEY_KEEP_SCREEN_ON, value) }

    override var themeMode: ThemeMode
        get() = ThemeMode.valueOf(settings.getString(KEY_THEME, ThemeMode.System.name))
        set(value) { settings.putString(KEY_THEME, value.name) }

    private companion object {
        const val KEY_DURATION = "duration"
        const val KEY_COUNT_IN = "count_in"
        const val KEY_WARNINGS = "warnings"
        const val KEY_SOUND = "sound_enabled"
        const val KEY_HAPTIC = "haptic_enabled"
        const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        const val KEY_THEME = "theme_mode"
    }
}
