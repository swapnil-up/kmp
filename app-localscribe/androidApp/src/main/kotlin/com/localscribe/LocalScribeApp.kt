package com.localscribe

import android.app.Application
import com.kmp.platform.AndroidContext
import com.kmp.preferences.createPreferences
import com.kmp.preferences.Preferences
import com.kmp.di.initKoin
import com.localscribe.di.appModule
import com.localscribe.recording.androidModule
import com.localscribe.theme.AppPreferences
import com.localscribe.transcription.transcriptionModule
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

class LocalScribeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidContext.init(this)
        initKoin(listOf(appModule, androidModule, platformModule, transcriptionModule))
    }
}

private val platformModule = module {
    single<PlatformActions> { AndroidPlatformActions(androidContext()) }
    single<Preferences> { createPreferences("localscribe") }
    single { AppPreferences(get()) }
}
