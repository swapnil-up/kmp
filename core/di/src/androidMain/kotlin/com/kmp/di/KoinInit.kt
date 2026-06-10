package com.kmp.di

import android.app.Application
import com.kmp.platform.AndroidContext
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin as koinStart
import org.koin.core.module.Module

actual fun initKoin(modules: List<Module>) {
    val app = AndroidContext.appContext as Application
    koinStart {
        androidContext(app)
        modules(modules)
    }
}
