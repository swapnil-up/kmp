package com.kmp.preferences

import android.content.Context
import com.kmp.platform.AndroidContext
import com.russhwolf.settings.SharedPreferencesSettings

actual fun createPreferences(name: String): Preferences {
    val context = AndroidContext.appContext ?: error("AndroidContext not initialized")
    val sharedPrefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
    val settings = SharedPreferencesSettings(sharedPrefs)
    return PreferencesImpl(settings)
}
