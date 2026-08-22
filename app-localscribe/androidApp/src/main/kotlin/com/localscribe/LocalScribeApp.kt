package com.localscribe

import android.app.Application
import com.kmp.platform.AndroidContext
import com.kmp.platform.initKoin
import com.localscribe.di.appModule
import com.localscribe.di.platformModule
import com.localscribe.recording.androidModule
import com.localscribe.transcription.transcriptionModule

class LocalScribeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidContext.init(this)
        initKoin(listOf(appModule, androidModule, platformModule, transcriptionModule))
    }
}
