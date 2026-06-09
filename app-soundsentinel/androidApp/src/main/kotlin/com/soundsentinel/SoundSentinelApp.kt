package com.soundsentinel

import android.app.Application
import com.kmp.di.initKoin
import com.soundsentinel.di.coreModule
import com.soundsentinel.di.platformModule

class SoundSentinelApp : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin(listOf(coreModule, platformModule))
    }
}
