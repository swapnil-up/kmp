package com.soundsentinel.platform

import android.content.Context
import android.database.sqlite.SQLiteException
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.soundsentinel.db.SoundSentinelDatabase

class DatabaseDriverFactory(private val context: Context) {
    fun createDriver(): SqlDriver {
        val driver = AndroidSqliteDriver(SoundSentinelDatabase.Schema, context, "soundsentinel.db")
        driver.execute(null, """
            CREATE TABLE IF NOT EXISTS AppSettings (
                id INTEGER NOT NULL PRIMARY KEY DEFAULT 1 CHECK (id = 1),
                trigger_threshold REAL NOT NULL DEFAULT 0.05,
                release_threshold REAL NOT NULL DEFAULT 0.02,
                tail_timeout_ms INTEGER NOT NULL DEFAULT 5000,
                pre_buffer_capacity INTEGER NOT NULL DEFAULT 220500,
                storage_limit_mb INTEGER NOT NULL DEFAULT 2048
            )
        """.trimIndent(), 0)
        driver.execute(null, "INSERT OR IGNORE INTO AppSettings(id) VALUES (1)", 0)
        try {
            driver.execute(null, "ALTER TABLE AppSettings ADD COLUMN retention_days INTEGER NOT NULL DEFAULT 14", 0)
        } catch (_: SQLiteException) { }
        return driver
    }
}
