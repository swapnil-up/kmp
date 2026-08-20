package org.incrementalemom.timer

data class DensityConfig(
    val startDuration: Int = 60,
    val endDuration: Int = 30,
    val decrement: Int = 3
) {
    val sessionIntervals: List<Int>
        get() {
            if (decrement <= 0) return listOf(startDuration)
            val intervals = mutableListOf<Int>()
            var current = startDuration
            while (current >= endDuration) {
                intervals.add(current)
                current -= decrement
            }
            return intervals
        }

    val totalSessions: Int get() = sessionIntervals.size

    companion object {
        val DEFAULT = DensityConfig()
    }
}

sealed interface TimerState {
    data object Idle : TimerState
    data class Starting(val count: Int) : TimerState
    data class Running(
        val totalSecondsRemaining: Long,
        val totalDurationSeconds: Long,
        val alertStep: Int?,
        val currentRoundDuration: Int = 60,
        val roundSecondsRemaining: Long = 0
    ) : TimerState {
        val currentRound: Int
            get() {
                if (totalSecondsRemaining <= 0) return totalRounds
                val elapsed = totalDurationSeconds - totalSecondsRemaining
                return (elapsed / currentRoundDuration + 1).toInt()
            }
        val totalRounds: Int
            get() = (totalDurationSeconds.toFloat() / currentRoundDuration).toInt().coerceAtLeast(1)
        val displayText: String
            get() = when (alertStep) {
                0 -> "GO!"
                1 -> "1"
                2 -> "2"
                3 -> "3"
                else -> {
                    val mins = roundSecondsRemaining / 60
                    val secs = roundSecondsRemaining % 60
                    "${mins}:${secs.toString().padStart(2, '0')}"
                }
            }
    }
    data class Finished(val message: String) : TimerState
}
