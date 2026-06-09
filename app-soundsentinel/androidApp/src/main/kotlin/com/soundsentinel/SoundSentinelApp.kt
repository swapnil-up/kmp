package com.soundsentinel

import android.app.Application
import com.kmp.platform.AndroidContext
import com.kmp.di.initKoin
import com.soundsentinel.di.coreModule
import com.soundsentinel.di.platformModule

class SoundSentinelApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidContext.init(this)
        initKoin(listOf(coreModule, platformModule))
    }
}
