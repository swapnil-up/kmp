package org.incrementalemom.timer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TimerEngineLoopTest {

    @Test
    fun `go sound at top of minute`() {
        val fake = FakeAlertPlayer()
        TimerEngine.processRunningTick(
            runningSeconds = 60, totalDurationSeconds = 600,
            alertPlayer = fake, activeWarnings = emptySet(),
            soundEnabled = true, hapticEnabled = true
        )
        assertTrue("go" in fake.playedSounds)
    }

    @Test
    fun `countdown sounds at alert step 3`() {
        val fake = FakeAlertPlayer()
        TimerEngine.processRunningTick(
            runningSeconds = 63, totalDurationSeconds = 600,
            alertPlayer = fake, activeWarnings = emptySet(),
            soundEnabled = true, hapticEnabled = true
        )
        assertEquals(listOf("three"), fake.playedSounds)
    }

    @Test
    fun `countdown sounds at alert step 2`() {
        val fake = FakeAlertPlayer()
        TimerEngine.processRunningTick(
            runningSeconds = 122, totalDurationSeconds = 600,
            alertPlayer = fake, activeWarnings = emptySet(),
            soundEnabled = true, hapticEnabled = true
        )
        assertEquals(listOf("two"), fake.playedSounds)
    }

    @Test
    fun `countdown sounds at alert step 1`() {
        val fake = FakeAlertPlayer()
        TimerEngine.processRunningTick(
            runningSeconds = 181, totalDurationSeconds = 600,
            alertPlayer = fake, activeWarnings = emptySet(),
            soundEnabled = true, hapticEnabled = true
        )
        assertEquals(listOf("one"), fake.playedSounds)
    }

    @Test
    fun `no sounds when sound disabled`() {
        val fake = FakeAlertPlayer()
        TimerEngine.processRunningTick(
            runningSeconds = 60, totalDurationSeconds = 600,
            alertPlayer = fake, activeWarnings = emptySet(),
            soundEnabled = false, hapticEnabled = true
        )
        assertTrue(fake.playedSounds.isEmpty())
    }

    @Test
    fun `no haptic when haptic disabled`() {
        val fake = FakeAlertPlayer()
        TimerEngine.processRunningTick(
            runningSeconds = 60, totalDurationSeconds = 600,
            alertPlayer = fake, activeWarnings = emptySet(),
            soundEnabled = true, hapticEnabled = false
        )
        assertEquals(0, fake.hapticCount)
    }

    @Test
    fun `no go haptic on very first tick of first minute`() {
        val fake = FakeAlertPlayer()
        TimerEngine.processRunningTick(
            runningSeconds = 60, totalDurationSeconds = 60,
            alertPlayer = fake, activeWarnings = emptySet(),
            soundEnabled = true, hapticEnabled = true
        )
        assertEquals(listOf("go"), fake.playedSounds)
        assertEquals(0, fake.hapticCount, "No haptic on first tick")
    }

    @Test
    fun `haptic fires on go after first minute`() {
        val fake = FakeAlertPlayer()
        TimerEngine.processRunningTick(
            runningSeconds = 60, totalDurationSeconds = 120,
            alertPlayer = fake, activeWarnings = emptySet(),
            soundEnabled = true, hapticEnabled = true
        )
        assertTrue(fake.hapticCount > 0, "Haptic should fire on go after first minute")
    }

    @Test
    fun `warning sound fires at configured second`() {
        val fake = FakeAlertPlayer()
        TimerEngine.processRunningTick(
            runningSeconds = 5, totalDurationSeconds = 600,
            alertPlayer = fake, activeWarnings = setOf(5),
            soundEnabled = true, hapticEnabled = true
        )
        assertTrue("five_remaining" in fake.playedSounds)
    }

    @Test
    fun `warning not fired at alert step seconds`() {
        val fake = FakeAlertPlayer()
        // secsInMinute=3 with activeWarnings containing 3 should be suppressed
        TimerEngine.processRunningTick(
            runningSeconds = 63, totalDurationSeconds = 600,
            alertPlayer = fake, activeWarnings = setOf(5, 10, 15, 30, 3),
            soundEnabled = true, hapticEnabled = true
        )
        assertEquals(listOf("three"), fake.playedSounds, "Only the countdown sound, not the warning")
    }

    @Test
    fun `returns Running state with correct alert step`() {
        val state = TimerEngine.processRunningTick(
            runningSeconds = 63, totalDurationSeconds = 600,
            alertPlayer = FakeAlertPlayer(), activeWarnings = emptySet(),
            soundEnabled = true, hapticEnabled = true
        )
        assertEquals(3, state.alertStep)
        assertEquals(600, state.totalDurationSeconds)
        assertEquals(63, state.totalSecondsRemaining)
    }

    @Test
    fun `returns Running state with null alert step for non-alert second`() {
        val state = TimerEngine.processRunningTick(
            runningSeconds = 65, totalDurationSeconds = 600,
            alertPlayer = FakeAlertPlayer(), activeWarnings = emptySet(),
            soundEnabled = true, hapticEnabled = true
        )
        assertEquals(null, state.alertStep)
    }
}
