package com.kmp.platform

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()

@SuppressLint("StaticFieldLeak")
object AndroidContext {
    private var _appContext: Context? = null
    fun init(context: Context) { _appContext = context }
    val appContext: Context? get() = _appContext
}
