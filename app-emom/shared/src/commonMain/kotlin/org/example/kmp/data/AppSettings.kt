package org.example.kmp.data

import com.russhwolf.settings.Settings

class AppSettings(private val settings: Settings = Settings()) {

    var defaultWorkDuration: Long
        get() = settings.getLong("default_work_duration", 25L * 60)
        set(value) = settings.putLong("default_work_duration", value)

    var defaultRestDuration: Long
        get() = settings.getLong("default_rest_duration", 5L * 60)
        set(value) = settings.putLong("default_rest_duration", value)

    var defaultRepetitions: Int
        get() = settings.getInt("default_repetitions", 4)
        set(value) = settings.putInt("default_repetitions", value)

    var soundEnabled: Boolean
        get() = settings.getBoolean("sound_enabled", true)
        set(value) = settings.putBoolean("sound_enabled", value)

    var vibrationEnabled: Boolean
        get() = settings.getBoolean("vibration_enabled", true)
        set(value) = settings.putBoolean("vibration_enabled", value)
}
