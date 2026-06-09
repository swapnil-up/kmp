package org.incrementalemom.timer

class FakeTimerPreferences : TimerPreferences {
    override var durationMinutes: Int = 10
    override var countInSeconds: Int = 5
    override var warnings: Set<Int> = setOf(5)
    override var soundEnabled: Boolean = true
    override var hapticEnabled: Boolean = true
    override var keepScreenOn: Boolean = true
    override var themeMode: ThemeMode = ThemeMode.System
}
