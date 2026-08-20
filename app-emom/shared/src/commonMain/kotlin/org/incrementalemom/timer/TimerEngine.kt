package org.incrementalemom.timer

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TimerEngine(
    private val alertPlayer: AlertPlayer,
    private val scope: CoroutineScope
) {
    private val _state = MutableStateFlow<TimerState>(TimerState.Idle)
    val state: StateFlow<TimerState> = _state.asStateFlow()

    var durationMinutes: Int = 10
        private set

    var roundDuration: Int = 60
        private set

    var countInSeconds: Int = 5
        private set

    var activeWarnings: Set<Int> = setOf(5)
        private set

    var soundEnabled: Boolean = true
        private set
    var hapticEnabled: Boolean = true
        private set

    private var timerJob: Job? = null
    private var timerGeneration = 0

    private val finishMessages = listOf(
        "You crushed it!",
        "Good job!",
        "Solid work!",
        "Nice one!",
        "Way to go!",
        "You killed it!"
    )

    fun setDuration(minutes: Int) {
        if (_state.value !is TimerState.Idle) return
        durationMinutes = minutes.coerceIn(1, 99)
    }

    fun setRoundDuration(seconds: Int) {
        if (_state.value !is TimerState.Idle) return
        roundDuration = seconds.coerceIn(10, 300)
    }

    fun setCountIn(seconds: Int) {
        if (_state.value !is TimerState.Idle) return
        countInSeconds = seconds.coerceIn(3, 60)
    }

    fun setWarnings(warnings: Set<Int>) {
        activeWarnings = warnings
    }

    fun setSoundEnabled(enabled: Boolean) { soundEnabled = enabled }
    fun setHapticEnabled(enabled: Boolean) { hapticEnabled = enabled }

    fun start() {
        if (_state.value !is TimerState.Idle) return
        timerJob?.cancel()
        val gen = ++timerGeneration
        timerJob = scope.launch {
            for (i in countInSeconds downTo 1) {
                if (gen != timerGeneration) return@launch
                if (i <= 3) {
                    if (hapticEnabled) alertPlayer.triggerHaptic()
                    if (soundEnabled) alertPlayer.playSound(numSound(i))
                }
                _state.value = TimerState.Starting(count = i)
                delay(1000L)
            }
            runTimer(gen)
        }
    }

    private suspend fun runTimer(gen: Int) {
        var runningSeconds = durationMinutes * 60L
        val totalDuration = runningSeconds
        val rd = roundDuration.toLong()

        while (runningSeconds > 0) {
            if (gen != timerGeneration) return
            val secsInRound = (runningSeconds % rd).toInt()
            val alertStep = getAlertStepForRound(runningSeconds, rd)

            _state.value = TimerState.Running(
                totalSecondsRemaining = runningSeconds,
                totalDurationSeconds = totalDuration,
                alertStep = alertStep,
                currentRoundDuration = roundDuration,
                roundSecondsRemaining = if (secsInRound == 0 && runningSeconds < totalDuration) rd else secsInRound.toLong()
            )

            when (alertStep) {
                3, 2, 1 -> {
                    if (hapticEnabled) alertPlayer.triggerHaptic()
                    if (soundEnabled) alertPlayer.playSound(numSound(alertStep))
                }
                0 -> {
                    if (runningSeconds < totalDuration && hapticEnabled) {
                        alertPlayer.triggerHaptic()
                    }
                    if (soundEnabled) alertPlayer.playSound("go")
                }
            }

            if (secsInRound in activeWarnings && secsInRound !in setOf(0, 1, 2, 3)) {
                if (hapticEnabled) alertPlayer.triggerHaptic()
                if (soundEnabled) alertPlayer.playSound(warningSound(secsInRound))
            }

            delay(1000L)
            runningSeconds--
        }

        if (hapticEnabled) alertPlayer.triggerHaptic()
        if (soundEnabled) alertPlayer.playSound("done")
        delay(300L)
        _state.value = TimerState.Finished(message = finishMessages.random())
    }

    fun addExtraRound() {
        val current = _state.value
        if (current !is TimerState.Running) return
        val newTotal = current.totalDurationSeconds + current.currentRoundDuration
        _state.value = current.copy(
            totalDurationSeconds = newTotal,
            totalSecondsRemaining = current.totalSecondsRemaining + current.currentRoundDuration
        )
    }

    fun reset() {
        timerJob?.cancel()
        timerJob = null
        timerGeneration++
        alertPlayer.stopAllSounds()
        _state.value = TimerState.Idle
    }

    companion object {
        internal fun processRunningTick(
            runningSeconds: Long,
            totalDurationSeconds: Long,
            alertPlayer: AlertPlayer,
            activeWarnings: Set<Int>,
            soundEnabled: Boolean,
            hapticEnabled: Boolean
        ): TimerState.Running {
            val alertStep = getAlertStepForRound(runningSeconds, 60L)
            val state = TimerState.Running(
                totalSecondsRemaining = runningSeconds,
                totalDurationSeconds = totalDurationSeconds,
                alertStep = alertStep,
                currentRoundDuration = 60,
                roundSecondsRemaining = runningSeconds % 60
            )

            when (alertStep) {
                3, 2, 1 -> {
                    if (hapticEnabled) alertPlayer.triggerHaptic()
                    if (soundEnabled) alertPlayer.playSound(numSound(alertStep))
                }
                0 -> {
                    if (runningSeconds < totalDurationSeconds && hapticEnabled) {
                        alertPlayer.triggerHaptic()
                    }
                    if (soundEnabled) alertPlayer.playSound("go")
                }
            }

            val secsInMinute = (runningSeconds % 60).toInt()
            if (secsInMinute in activeWarnings && secsInMinute !in setOf(0, 1, 2, 3)) {
                if (hapticEnabled) alertPlayer.triggerHaptic()
                if (soundEnabled) alertPlayer.playSound(warningSound(secsInMinute))
            }

            return state
        }

        internal fun getAlertStep(totalSeconds: Long): Int? =
            getAlertStepForRound(totalSeconds, 60L)

        internal fun getAlertStepForRound(totalSeconds: Long, roundDuration: Long): Int? {
            if (totalSeconds <= 0 || roundDuration <= 0) return null
            val secsInRound = (totalSeconds % roundDuration).toInt()
            return when (secsInRound) {
                3 -> 3
                2 -> 2
                1 -> 1
                0 -> 0
                else -> null
            }
        }

        internal fun numSound(n: Int) = when (n) {
            1 -> "one"
            2 -> "two"
            3 -> "three"
            else -> n.toString()
        }

        internal fun warningSound(seconds: Int) = when (seconds) {
            5 -> "five_remaining"
            10 -> "ten_remaining"
            15 -> "fifteen_remaining"
            30 -> "thirty_remaining"
            else -> seconds.toString()
        }
    }
}
