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

internal class PreferencesImpl(
    private val settings: com.russhwolf.settings.Settings
) : Preferences {
    override fun getString(key: String, default: String): String =
        settings.getString(key, default)
    override fun putString(key: String, value: String) =
        settings.putString(key, value)

    override fun getInt(key: String, default: Int): Int =
        settings.getInt(key, default)
    override fun putInt(key: String, value: Int) =
        settings.putInt(key, value)

    override fun getBoolean(key: String, default: Boolean): Boolean =
        settings.getBoolean(key, default)
    override fun putBoolean(key: String, value: Boolean) =
        settings.putBoolean(key, value)

    override fun getLong(key: String, default: Long): Long =
        settings.getLong(key, default)
    override fun putLong(key: String, value: Long) =
        settings.putLong(key, value)

    override fun getFloat(key: String, default: Float): Float =
        settings.getFloat(key, default)
    override fun putFloat(key: String, value: Float) =
        settings.putFloat(key, value)

    override fun remove(key: String) = settings.remove(key)
    override fun clear() = settings.clear()
}
