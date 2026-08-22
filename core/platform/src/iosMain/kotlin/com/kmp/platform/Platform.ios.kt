package com.kmp.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.ComposeUIViewController
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.Clock
import org.koin.core.context.startKoin as koinStart
import org.koin.core.module.Module

actual fun createSqlDriver(schema: SqlSchema<QueryResult.Value<Unit>>, name: String): SqlDriver {
    return NativeSqliteDriver(schema, name)
}

actual fun initKoin(modules: List<Module>) {
    koinStart {
        modules(modules)
    }
}

actual val IoDispatcher: CoroutineDispatcher = Dispatchers.Default

actual fun currentTimeMillis(): Long =
    Clock.System.now().toEpochMilliseconds()

fun iosMainViewController(app: @Composable () -> Unit) = ComposeUIViewController { app() }
