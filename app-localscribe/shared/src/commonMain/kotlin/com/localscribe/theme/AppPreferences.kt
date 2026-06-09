package com.localscribe.theme

import com.kmp.preferences.Preferences
import com.kmp.preferences.enumPref

class AppPreferences(prefs: Preferences) {
    var themeMode by enumPref(prefs, THEME, ThemeMode.System)

    private companion object {
        const val THEME = "theme_mode"
    }
}
