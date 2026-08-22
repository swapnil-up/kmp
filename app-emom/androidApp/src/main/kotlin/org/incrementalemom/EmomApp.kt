package org.incrementalemom

import android.app.Application
import com.kmp.platform.initKoin
import com.kmp.platform.AndroidContext
import org.incrementalemom.di.appModule

class EmomApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidContext.init(this)
        initKoin(listOf(appModule))
    }
}
