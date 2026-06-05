package com.localscribe.theme

enum class ThemeMode {
    System,
    Light,
    Dark,
}

interface ThemeRepository {
    fun getMode(): ThemeMode
    fun setMode(mode: ThemeMode)
}
