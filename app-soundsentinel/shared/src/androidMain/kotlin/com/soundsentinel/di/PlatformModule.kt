package com.soundsentinel.di

import com.soundsentinel.data.repository.AudioClipRepository
import com.soundsentinel.data.repository.SessionRepository
import com.soundsentinel.db.SoundSentinelDatabase
import com.soundsentinel.platform.AudioClipRepositoryImpl
import com.soundsentinel.platform.AudioRecorder
import com.soundsentinel.platform.DatabaseDriverFactory
import com.soundsentinel.platform.SessionRepositoryImpl
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val platformModule = module {
    single { DatabaseDriverFactory(androidContext()) }
    single { SoundSentinelDatabase(get<DatabaseDriverFactory>().createDriver()) }
    single<SessionRepository> { SessionRepositoryImpl(get()) }
    single<AudioClipRepository> { AudioClipRepositoryImpl(get()) }
    single { AudioRecorder() }
}
