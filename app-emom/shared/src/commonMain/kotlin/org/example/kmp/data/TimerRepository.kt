package org.example.kmp.data

import app.cash.sqldelight.db.SqlDriver
import org.example.kmp.db.ProudUtilityDatabase

class TimerRepository(driver: SqlDriver) {
    private val database = ProudUtilityDatabase(driver)
    private val queries = database.proudUtilityDatabaseQueries

    fun insertSession(
        startTime: Long,
        endTime: Long?,
        durationSeconds: Long,
        sessionType: String,
        completed: Boolean
    ) {
        queries.insertSession(
            start_time = startTime,
            end_time = endTime,
            duration_seconds = durationSeconds,
            session_type = sessionType,
            completed = if (completed) 1L else 0L
        )
    }

    fun allSessions(): List<TimerSession> {
        return queries.allSessions().executeAsList().map { row ->
            TimerSession(
                id = row.id,
                startTime = row.start_time,
                endTime = row.end_time,
                durationSeconds = row.duration_seconds,
                sessionType = row.session_type,
                completed = row.completed == 1L
            )
        }
    }

    fun insertPreset(
        name: String,
        workDurationSeconds: Long,
        restDurationSeconds: Long,
        repetitions: Int
    ) {
        queries.insertPreset(
            name = name,
            work_duration_seconds = workDurationSeconds,
            rest_duration_seconds = restDurationSeconds,
            repetitions = repetitions.toLong()
        )
    }

    fun allPresets(): List<TimerPreset> {
        return queries.allPresets().executeAsList().map { row ->
            TimerPreset(
                id = row.id,
                name = row.name,
                workDurationSeconds = row.work_duration_seconds,
                restDurationSeconds = row.rest_duration_seconds,
                repetitions = row.repetitions.toInt()
            )
        }
    }
}

data class TimerSession(
    val id: Long,
    val startTime: Long,
    val endTime: Long?,
    val durationSeconds: Long,
    val sessionType: String,
    val completed: Boolean
)

data class TimerPreset(
    val id: Long,
    val name: String,
    val workDurationSeconds: Long,
    val restDurationSeconds: Long,
    val repetitions: Int
)
