package com.kmp.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import app.cash.sqldelight.driver.native.NativeSqliteDriver

actual fun createSqlDriver(schema: SqlSchema<QueryResult.Value<Unit>>, name: String): SqlDriver {
    return NativeSqliteDriver(schema, name)
}
