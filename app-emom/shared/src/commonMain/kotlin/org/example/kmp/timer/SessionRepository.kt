package org.example.kmp.timer

import app.cash.sqldelight.db.SqlDriver
import org.example.kmp.currentTimeMillis
import org.example.kmp.db.EmomSession
import org.example.kmp.db.ProudUtilityDatabase

class SessionRepository(driver: SqlDriver) {
    private val database = ProudUtilityDatabase(driver)
    private val queries = database.emomSessionQueries

    fun save(
        durationMinutes: Int,
        roundsCompleted: Int,
        countInSeconds: Int,
        warnings: Set<Int>,
        soundEnabled: Boolean,
        hapticEnabled: Boolean
    ) {
        queries.insert(
            start_time = currentTimeMillis(),
            duration_minutes = durationMinutes.toLong(),
            rounds_completed = roundsCompleted.toLong(),
            count_in_seconds = countInSeconds.toLong(),
            warnings = warnings.joinToString(","),
            sound_enabled = if (soundEnabled) 1L else 0L,
            haptic_enabled = if (hapticEnabled) 1L else 0L
        )
    }

    fun getAll(): List<EmomSession> = queries.selectAll().executeAsList()
}
