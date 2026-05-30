package org.example.kmp.timer

sealed interface TimerState {
    data object Idle : TimerState
    data class Starting(val count: Int) : TimerState
    data class Running(
        val totalSecondsRemaining: Long,
        val totalDurationSeconds: Long,
        val alertStep: Int?
    ) : TimerState {
        val currentRound: Int
            get() {
                if (totalSecondsRemaining <= 0) return totalRounds
                return ((totalDurationSeconds - totalSecondsRemaining) / 60 + 1).toInt()
            }
        val totalRounds: Int
            get() = (totalDurationSeconds / 60).toInt()
    }
    data class Finished(val message: String) : TimerState
}
