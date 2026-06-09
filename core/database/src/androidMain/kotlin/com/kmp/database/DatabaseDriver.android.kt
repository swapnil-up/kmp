package com.kmp.database

import android.content.Context
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.kmp.platform.AndroidContext

actual fun createSqlDriver(schema: SqlSchema<QueryResult.Value<Unit>>, name: String): SqlDriver {
    val context: Context = AndroidContext.appContext
        ?: error("AndroidContext not initialized, call AndroidContext.init(context) in your Application.onCreate()")
    return AndroidSqliteDriver(schema, context, name)
}
