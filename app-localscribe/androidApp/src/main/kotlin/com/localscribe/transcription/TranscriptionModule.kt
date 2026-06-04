package com.localscribe.transcription

import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val transcriptionModule = module {
    single { AudioDecoder() }
    single<TranscriptionEngine> { WhisperEngine(get()) }
    single<ModelManager> { AndroidModelManager(androidContext()) }
}
