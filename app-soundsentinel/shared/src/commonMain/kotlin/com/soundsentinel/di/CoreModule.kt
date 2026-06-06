package com.soundsentinel.di

import com.soundsentinel.core.engine.RecordingEngine
import org.koin.dsl.module

val coreModule = module {
    single { RecordingEngine() }
}
