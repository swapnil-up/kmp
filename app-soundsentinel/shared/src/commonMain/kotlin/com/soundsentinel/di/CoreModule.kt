package com.soundsentinel.di

import com.soundsentinel.core.engine.RecordingEngine
import com.soundsentinel.ui.UiStateController
import org.koin.dsl.module

val coreModule = module {
    single { RecordingEngine() }
    single { UiStateController(get(), get(), get(), get()) }
}
