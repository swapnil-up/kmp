package com.localscribe.di

import com.localscribe.data.DatabaseDriverFactory
import com.localscribe.data.TranscriptRepository
import com.localscribe.db.LocalScribeDatabase
import com.localscribe.features.history.HistoryViewModel
import com.localscribe.features.recording.RecordingViewModel
import com.localscribe.features.transcribing.TranscribingViewModel
import com.localscribe.features.transcript.TranscriptViewModel
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single { LocalScribeDatabase(get<DatabaseDriverFactory>().createDriver()) }
    single { TranscriptRepository(get()) }
    viewModel { RecordingViewModel(get()) }
    viewModel { HistoryViewModel(get()) }
    viewModel { TranscriptViewModel(get()) }
    viewModel { TranscribingViewModel(get(), get(), get()) }
}

fun initKoin() {
    startKoin {
        modules(appModule)
    }
}
