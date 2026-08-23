package com.kmp.preferences

import com.russhwolf.settings.NSUserDefaultsSettings
import platform.Foundation.NSUserDefaults

actual fun createPreferences(name: String): Preferences {
    val defaults = NSUserDefaults(suiteName = name) ?: error("Failed to create NSUserDefaults for $name")
    val settings = NSUserDefaultsSettings(defaults)
    return PreferencesImpl(settings)
}
