package com.soundsentinel.platform

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.soundsentinel.db.SoundSentinelDatabase

class DatabaseDriverFactory(private val context: Context) {
    fun createDriver(): SqlDriver {
        return AndroidSqliteDriver(SoundSentinelDatabase.Schema, context, "soundsentinel.db")
    }
}
