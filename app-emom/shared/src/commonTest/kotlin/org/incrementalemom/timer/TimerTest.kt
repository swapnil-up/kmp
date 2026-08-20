package org.incrementalemom.timer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TimerEngineCompanionTest {
    @Test
    fun getAlertStep_returnsNullForZero() {
        assertNull(TimerEngine.getAlertStep(0))
    }

    @Test
    fun getAlertStep_returnsNullForNegative() {
        assertNull(TimerEngine.getAlertStep(-1))
    }

    @Test
    fun getAlertStep_returns3AtThreeSecondsIntoMinute() {
        assertEquals(3, TimerEngine.getAlertStep(63))
    }

    @Test
    fun getAlertStep_returns2AtTwoSecondsIntoMinute() {
        assertEquals(2, TimerEngine.getAlertStep(122))
    }

    @Test
    fun getAlertStep_returns1AtOneSecondIntoMinute() {
        assertEquals(1, TimerEngine.getAlertStep(181))
    }

    @Test
    fun getAlertStep_returns0AtTopOfMinute() {
        assertEquals(0, TimerEngine.getAlertStep(60))
    }

    @Test
    fun getAlertStep_returnsNullForNonAlertSecond() {
        assertNull(TimerEngine.getAlertStep(65))
    }

    @Test
    fun numSound_maps1to3Correctly() {
        assertEquals("one", TimerEngine.numSound(1))
        assertEquals("two", TimerEngine.numSound(2))
        assertEquals("three", TimerEngine.numSound(3))
    }

    @Test
    fun warningSound_mapsCorrectly() {
        assertEquals("five_remaining", TimerEngine.warningSound(5))
        assertEquals("ten_remaining", TimerEngine.warningSound(10))
        assertEquals("fifteen_remaining", TimerEngine.warningSound(15))
        assertEquals("thirty_remaining", TimerEngine.warningSound(30))
    }

    @Test
    fun numSound_fallsBackToNumberString() {
        assertEquals("4", TimerEngine.numSound(4))
        assertEquals("0", TimerEngine.numSound(0))
        assertEquals("100", TimerEngine.numSound(100))
    }
}

class TimerStateRunningTest {
    @Test
    fun totalRounds_computedFromDuration() {
        val state = TimerState.Running(
            totalSecondsRemaining = 600,
            totalDurationSeconds = 600,
            alertStep = null
        )
        assertEquals(10, state.totalRounds)
    }

    @Test
    fun currentRound_startsAt1() {
        val state = TimerState.Running(
            totalSecondsRemaining = 600,
            totalDurationSeconds = 600,
            alertStep = null
        )
        assertEquals(1, state.currentRound)
    }

    @Test
    fun currentRound_incrementsAfterMinuteElapses() {
        val state = TimerState.Running(
            totalSecondsRemaining = 540,
            totalDurationSeconds = 600,
            alertStep = null
        )
        assertEquals(2, state.currentRound)
    }

    @Test
    fun currentRound_equalsTotalRoundsAtEnd() {
        val state = TimerState.Running(
            totalSecondsRemaining = 1,
            totalDurationSeconds = 600,
            alertStep = null
        )
        assertEquals(10, state.currentRound)
    }

    @Test
    fun currentRound_handlesZeroRemaining() {
        val state = TimerState.Running(
            totalSecondsRemaining = 0,
            totalDurationSeconds = 60,
            alertStep = null
        )
        assertEquals(1, state.currentRound)
    }

    @Test
    fun displayText_showsGoForAlertStep0() {
        val state = TimerState.Running(
            totalSecondsRemaining = 60,
            totalDurationSeconds = 600,
            alertStep = 0
        )
        assertEquals("GO!", state.displayText)
    }

    @Test
    fun displayText_showsCountdownForAlertStep() {
        assertEquals("3", TimerState.Running(63, 600, 3).displayText)
        assertEquals("2", TimerState.Running(122, 600, 2).displayText)
        assertEquals("1", TimerState.Running(181, 600, 1).displayText)
    }

    @Test
    fun displayText_formatsMinutesAndSeconds() {
        val state = TimerState.Running(
            totalSecondsRemaining = 125,
            totalDurationSeconds = 600,
            alertStep = null,
            roundSecondsRemaining = 125
        )
        assertEquals("2:05", state.displayText)
    }

    @Test
    fun displayText_padsSecondsWithZero() {
        val state = TimerState.Running(
            totalSecondsRemaining = 63,
            totalDurationSeconds = 600,
            alertStep = null,
            roundSecondsRemaining = 63
        )
        assertEquals("1:03", state.displayText)
    }
}
