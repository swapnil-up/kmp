package com.kmp.grep

import android.app.Application
import com.kmp.grep.di.androidModule
import com.kmp.grep.di.commonModule
import com.kmp.platform.AndroidContext
import com.kmp.platform.initKoin

class GrepApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidContext.init(this)
        initKoin(listOf(commonModule, androidModule))
    }
}
