package com.localscribe

import android.app.Application
import com.kmp.di.initKoin
import com.localscribe.di.appModule
import com.localscribe.recording.androidModule
import com.localscribe.theme.AndroidThemeRepository
import com.localscribe.theme.ThemeRepository
import com.localscribe.transcription.transcriptionModule
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

class LocalScribeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin(listOf(appModule, androidModule, platformModule, transcriptionModule))
    }
}

private val platformModule = module {
    single<PlatformActions> { AndroidPlatformActions(androidContext()) }
    single<ThemeRepository> { AndroidThemeRepository(androidContext()) }
}
