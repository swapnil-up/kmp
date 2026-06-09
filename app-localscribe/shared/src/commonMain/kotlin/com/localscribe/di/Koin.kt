package com.localscribe.di

import com.kmp.database.createSqlDriver
import com.localscribe.PlatformActions
import com.localscribe.clock.Clock
import com.localscribe.clock.SystemClock
import com.localscribe.data.SqlDelightTranscriptRepository
import com.localscribe.db.LocalScribeDatabase
import com.localscribe.domain.TranscriptRepository
import com.localscribe.features.history.HistoryViewModel
import com.localscribe.features.recording.RecordingViewModel
import com.localscribe.features.settings.SettingsViewModel
import com.localscribe.features.transcribing.TranscribingViewModel
import com.localscribe.features.transcript.TranscriptViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single<Clock> { SystemClock }
    single { LocalScribeDatabase(createSqlDriver(LocalScribeDatabase.Schema, "localscribe.db")) }
    single<TranscriptRepository> { SqlDelightTranscriptRepository(get()) }
    viewModel { RecordingViewModel(get(), get()) }
    viewModel { HistoryViewModel(get()) }
    viewModel { TranscriptViewModel(get(), get<PlatformActions>()) }
    viewModel { TranscribingViewModel(get(), get(), get(), get()) }
    viewModel { SettingsViewModel(get(), get()) }
}
