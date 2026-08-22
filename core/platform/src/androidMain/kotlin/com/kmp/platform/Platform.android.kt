package com.kmp.platform

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin as koinStart
import org.koin.core.module.Module

@SuppressLint("StaticFieldLeak")
object AndroidContext {
    private var _appContext: Context? = null
    fun init(context: Context) { _appContext = context }
    val appContext: Context? get() = _appContext
}

actual fun createSqlDriver(schema: SqlSchema<QueryResult.Value<Unit>>, name: String): SqlDriver {
    val context: Context = AndroidContext.appContext
        ?: error("AndroidContext not initialized, call AndroidContext.init(context) in your Application.onCreate()")
    return AndroidSqliteDriver(schema, context, name)
}

actual fun initKoin(modules: List<Module>) {
    val app = AndroidContext.appContext as Application
    koinStart {
        androidContext(app)
        modules(modules)
    }
}

actual val IoDispatcher: CoroutineDispatcher = Dispatchers.IO

actual fun currentTimeMillis(): Long = System.currentTimeMillis()
