package org.incrementalemom.timer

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
        val displayText: String
            get() = when (alertStep) {
                0 -> "GO!"
                1 -> "1"
                2 -> "2"
                3 -> "3"
                else -> {
                    val mins = totalSecondsRemaining / 60
                    val secs = totalSecondsRemaining % 60
                    "${mins}:${secs.toString().padStart(2, '0')}"
                }
            }
    }
    data class Finished(val message: String) : TimerState
}
