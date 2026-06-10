package com.soundsentinel.di

import com.kmp.preferences.Preferences
import com.kmp.preferences.createPreferences
import com.soundsentinel.data.repository.AppSettingsRepository
import com.soundsentinel.data.repository.AudioClipRepository
import com.soundsentinel.data.repository.RecoveryLogRepository
import com.soundsentinel.data.repository.SessionRepository
import com.soundsentinel.db.SoundSentinelDatabase
import com.soundsentinel.platform.AndroidUiStateProvider
import com.soundsentinel.platform.AudioClipRepositoryImpl
import com.soundsentinel.platform.AudioRecorder
import com.soundsentinel.platform.DatabaseDriverFactory
import com.soundsentinel.platform.Exporter
import com.soundsentinel.platform.RecoveryLogRepositoryImpl
import com.soundsentinel.platform.SessionRepositoryImpl
import com.soundsentinel.platform.StorageManager
import com.soundsentinel.platform.UiStateProvider
import com.soundsentinel.platform.WavPlayer
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val platformModule = module {
    single { DatabaseDriverFactory(androidContext()) }
    single { SoundSentinelDatabase(get<DatabaseDriverFactory>().createDriver()) }
    single<SessionRepository> { SessionRepositoryImpl(get()) }
    single<AudioClipRepository> { AudioClipRepositoryImpl(get()) }
    single<RecoveryLogRepository> { RecoveryLogRepositoryImpl(get()) }
    single<Preferences> { createPreferences("soundsentinel") }
    single { AppSettingsRepository(get()) }
    single { WavPlayer() }
    single { Exporter(androidContext()) }
    single { StorageManager(androidContext(), get()) }
    single { AudioRecorder() }
    single<UiStateProvider> { AndroidUiStateProvider(androidContext(), get()) }
}
