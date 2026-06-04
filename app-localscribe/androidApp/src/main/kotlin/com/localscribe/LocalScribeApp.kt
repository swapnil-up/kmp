package com.localscribe

import android.app.Application
import com.localscribe.data.AndroidDriverFactory
import com.localscribe.data.DatabaseDriverFactory
import com.localscribe.di.appModule
import com.localscribe.recording.androidModule
import com.localscribe.transcription.transcriptionModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.dsl.module

class LocalScribeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@LocalScribeApp)
            modules(appModule, androidModule, platformModule, transcriptionModule)
        }
    }
}

private val platformModule = module {
    single<DatabaseDriverFactory> { AndroidDriverFactory(androidContext()) }
}
