package com.soundsentinel

import android.app.Application
import com.soundsentinel.di.coreModule
import com.soundsentinel.di.platformModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class SoundSentinelApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@SoundSentinelApp)
            modules(coreModule, platformModule)
        }
    }
}
