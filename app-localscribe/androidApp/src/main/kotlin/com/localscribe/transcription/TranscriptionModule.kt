package com.localscribe.transcription

import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val transcriptionModule = module {
    single<AudioDecoder> { AndroidAudioDecoder() }
    single<WhisperNative> { JniWhisperNative }
    single<TranscriptionEngine> { WhisperEngine(get(), get()) }
    single<ModelManager> { AndroidModelManager(androidContext()) }
}
