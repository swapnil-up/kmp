package org.incrementalemom.timer

class FakeTimerPreferences {
    var durationMinutes: Int = 10
    var countInSeconds: Int = 5
    var warnings: Set<Int> = setOf(5)
    var soundEnabled: Boolean = true
    var hapticEnabled: Boolean = true
    var keepScreenOn: Boolean = true
    var themeMode: ThemeMode = ThemeMode.System
}
