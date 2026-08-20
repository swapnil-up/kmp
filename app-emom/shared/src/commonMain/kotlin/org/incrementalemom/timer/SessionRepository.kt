package org.incrementalemom.timer

import app.cash.sqldelight.db.SqlDriver
import com.kmp.platform.currentTimeMillis
import org.incrementalemom.db.EmomSession
import org.incrementalemom.db.EmomDatabase

class SessionRepository(driver: SqlDriver) {
    private val database = EmomDatabase(driver)
    private val queries = database.emomSessionQueries

    fun save(
        durationMinutes: Int,
        roundsCompleted: Int,
        countInSeconds: Int,
        warnings: Set<Int>,
        soundEnabled: Boolean,
        hapticEnabled: Boolean,
        roundDuration: Int = 60
    ) {
        queries.insert(
            start_time = currentTimeMillis(),
            duration_minutes = durationMinutes.toLong(),
            rounds_completed = roundsCompleted.toLong(),
            count_in_seconds = countInSeconds.toLong(),
            warnings = warnings.joinToString(","),
            sound_enabled = if (soundEnabled) 1L else 0L,
            haptic_enabled = if (hapticEnabled) 1L else 0L,
            round_duration = roundDuration.toLong()
        )
    }

    fun getAll(): List<EmomSession> = queries.selectAll().executeAsList()
}
