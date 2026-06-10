package com.kmp.di

import org.koin.core.context.startKoin as koinStart
import org.koin.core.module.Module

actual fun initKoin(modules: List<Module>) {
    koinStart {
        modules(modules)
    }
}
