package org.incrementalemom.timer

import kotlin.test.Test
import kotlin.test.assertEquals

class TimerPreferencesTest {
    @Test
    fun `read and write duration through interface`() {
        val prefs: TimerPreferences = FakeTimerPreferences()
        assertEquals(10, prefs.durationMinutes)
        prefs.durationMinutes = 25
        assertEquals(25, prefs.durationMinutes)
    }

    @Test
    fun `read and write count-in through interface`() {
        val prefs: TimerPreferences = FakeTimerPreferences()
        assertEquals(5, prefs.countInSeconds)
        prefs.countInSeconds = 10
        assertEquals(10, prefs.countInSeconds)
    }

    @Test
    fun `read and write warnings through interface`() {
        val prefs: TimerPreferences = FakeTimerPreferences()
        assertEquals(setOf(5), prefs.warnings)
        prefs.warnings = setOf(10, 30)
        assertEquals(setOf(10, 30), prefs.warnings)
    }

    @Test
    fun `read and write sound enabled through interface`() {
        val prefs: TimerPreferences = FakeTimerPreferences()
        assertEquals(true, prefs.soundEnabled)
        prefs.soundEnabled = false
        assertEquals(false, prefs.soundEnabled)
    }

    @Test
    fun `read and write haptic enabled through interface`() {
        val prefs: TimerPreferences = FakeTimerPreferences()
        assertEquals(true, prefs.hapticEnabled)
        prefs.hapticEnabled = false
        assertEquals(false, prefs.hapticEnabled)
    }

    @Test
    fun `read and write theme mode through interface`() {
        val prefs: TimerPreferences = FakeTimerPreferences()
        assertEquals(ThemeMode.System, prefs.themeMode)
        prefs.themeMode = ThemeMode.Dark
        assertEquals(ThemeMode.Dark, prefs.themeMode)
    }

    @Test
    fun `default values match engine defaults`() {
        val prefs: TimerPreferences = FakeTimerPreferences()
        assertEquals(10, prefs.durationMinutes)
        assertEquals(5, prefs.countInSeconds)
        assertEquals(setOf(5), prefs.warnings)
        assertEquals(true, prefs.soundEnabled)
        assertEquals(true, prefs.hapticEnabled)
        assertEquals(ThemeMode.System, prefs.themeMode)
    }
}
