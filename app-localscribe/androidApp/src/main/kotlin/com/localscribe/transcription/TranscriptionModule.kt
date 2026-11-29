package com.localscribe.transcription

import com.kmp.modelstore.ModelStore
import com.kmp.modelstore.createModelStore
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val transcriptionModule = module {
    single<AudioDecoder> { AndroidAudioDecoder() }
    single<WhisperNative> { JniWhisperNative }
    single<TranscriptionEngine> { WhisperEngine(get(), get()) }

    // The model store owns the download, the checksum verification, and the
    // eviction policy. The app's model manager is a thin adapter over it.
    single<ModelStore> { createModelStore(androidContext()) }
    single<ModelManager> { StoreModelManager(get()) }
}
