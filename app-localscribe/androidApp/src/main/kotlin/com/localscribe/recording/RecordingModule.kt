package com.localscribe.recording

import com.localscribe.features.recording.Recorder
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val androidModule = module {
    single<Recorder> { AndroidRecorder(androidContext()) }
}
