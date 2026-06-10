package com.soundsentinel.di

import com.soundsentinel.ui.UiStateController
import org.koin.dsl.module

val soundSentinelModule = module {
    single { UiStateController(get(), get(), get(), get()) }
}
