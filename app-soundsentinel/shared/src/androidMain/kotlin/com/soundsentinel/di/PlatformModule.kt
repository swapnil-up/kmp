package com.soundsentinel.di

import com.soundsentinel.data.repository.AudioClipRepository
import com.soundsentinel.data.repository.RecoveryLogRepository
import com.soundsentinel.data.repository.SessionRepository
import com.soundsentinel.data.repository.SettingsRepository
import com.soundsentinel.db.SoundSentinelDatabase
import com.soundsentinel.platform.AudioClipRepositoryImpl
import com.soundsentinel.platform.AudioRecorder
import com.soundsentinel.platform.DatabaseDriverFactory
import com.soundsentinel.platform.Exporter
import com.soundsentinel.platform.RecoveryLogRepositoryImpl
import com.soundsentinel.platform.SessionRepositoryImpl
import com.soundsentinel.platform.SettingsRepositoryImpl
import com.soundsentinel.platform.StorageManager
import com.soundsentinel.platform.WavPlayer
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val platformModule = module {
    single { DatabaseDriverFactory(androidContext()) }
    single { SoundSentinelDatabase(get<DatabaseDriverFactory>().createDriver()) }
    single<SessionRepository> { SessionRepositoryImpl(get()) }
    single<AudioClipRepository> { AudioClipRepositoryImpl(get()) }
    single<RecoveryLogRepository> { RecoveryLogRepositoryImpl(get()) }
    single<SettingsRepository> { SettingsRepositoryImpl(get()) }
    single { WavPlayer() }
    single { Exporter(androidContext()) }
    single { StorageManager(androidContext(), get()) }
    single { AudioRecorder() }
}
