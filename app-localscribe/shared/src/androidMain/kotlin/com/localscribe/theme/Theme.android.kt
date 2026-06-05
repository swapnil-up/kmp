package com.localscribe.theme

import android.content.Context

class AndroidThemeRepository(
    private val context: Context,
) : ThemeRepository {

    private val prefs = context.getSharedPreferences("localscribe_theme", Context.MODE_PRIVATE)

    override fun getMode(): ThemeMode {
        return when (prefs.getString("theme_mode", null)) {
            "Light" -> ThemeMode.Light
            "Dark" -> ThemeMode.Dark
            else -> ThemeMode.System
        }
    }

    override fun setMode(mode: ThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
    }
}
