package com.soundsentinel

import android.app.Application
import com.kmp.engine.audio.di.audioEngineModule
import com.kmp.platform.AndroidContext
import com.kmp.platform.initKoin
import com.soundsentinel.di.platformModule
import com.soundsentinel.di.soundSentinelModule

class SoundSentinelApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidContext.init(this)
        initKoin(listOf(audioEngineModule, soundSentinelModule, platformModule))
    }
}
