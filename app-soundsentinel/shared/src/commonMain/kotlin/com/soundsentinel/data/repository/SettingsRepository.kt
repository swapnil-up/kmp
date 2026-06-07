package com.soundsentinel.data.repository

import com.soundsentinel.core.Settings

interface SettingsRepository {
    suspend fun load(): Settings
    suspend fun save(settings: Settings)
}
