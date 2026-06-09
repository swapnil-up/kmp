package com.localscribe.data

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.localscribe.db.LocalScribeDatabase

class AndroidDriverFactory(private val context: Context) : DatabaseDriverFactory {
    override fun createDriver(): SqlDriver {
        return AndroidSqliteDriver(LocalScribeDatabase.Schema, context, "localscribe.db")
    }
}
