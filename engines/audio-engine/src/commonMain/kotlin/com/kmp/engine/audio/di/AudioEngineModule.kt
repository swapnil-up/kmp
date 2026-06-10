package com.kmp.engine.audio.di

import com.kmp.engine.audio.RecordingEngine
import org.koin.dsl.module

val audioEngineModule = module {
    single { RecordingEngine() }
}
