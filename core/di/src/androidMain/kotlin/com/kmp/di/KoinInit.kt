package com.kmp.di

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin as koinStart
import org.koin.core.module.Module

fun Application.initKoin(modules: List<Module>) {
    koinStart {
        androidContext(this@initKoin)
        modules(modules)
    }
}
