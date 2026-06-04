package com.localscribe.data

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.localscribe.db.LocalScribeDatabase

class IosDriverFactory : DatabaseDriverFactory {
    override fun createDriver(): SqlDriver {
        return NativeSqliteDriver(LocalScribeDatabase.Schema, "localscribe.db")
    }
}
