package com.soundsentinel.data.repository

import com.kmp.preferences.Preferences
import com.kmp.preferences.floatPref
import com.kmp.preferences.intPref
import com.kmp.preferences.longPref
import com.soundsentinel.core.Settings

class AppSettingsRepository(prefs: Preferences) {
    var triggerThreshold by floatPref(prefs, TRIGGER_THRESHOLD, 0.01f)
    var releaseThreshold by floatPref(prefs, RELEASE_THRESHOLD, 0.004f)
    var tailTimeoutMs by longPref(prefs, TAIL_TIMEOUT, 5000L)
    var preBufferCapacity by intPref(prefs, PRE_BUFFER_CAPACITY, 220500)
    var storageLimitMb by intPref(prefs, STORAGE_LIMIT_MB, 2048)
    var retentionDays by intPref(prefs, RETENTION_DAYS, 14)

    fun load(): Settings = Settings(
        triggerThreshold = triggerThreshold,
        releaseThreshold = releaseThreshold,
        tailTimeoutMs = tailTimeoutMs,
        preBufferCapacity = preBufferCapacity,
        storageLimitMb = storageLimitMb,
        retentionDays = retentionDays,
    ).validate()

    fun save(settings: Settings) {
        triggerThreshold = settings.triggerThreshold
        releaseThreshold = settings.releaseThreshold
        tailTimeoutMs = settings.tailTimeoutMs
        preBufferCapacity = settings.preBufferCapacity
        storageLimitMb = settings.storageLimitMb
        retentionDays = settings.retentionDays
    }

    private companion object {
        const val TRIGGER_THRESHOLD = "trigger_threshold"
        const val RELEASE_THRESHOLD = "release_threshold"
        const val TAIL_TIMEOUT = "tail_timeout_ms"
        const val PRE_BUFFER_CAPACITY = "pre_buffer_capacity"
        const val STORAGE_LIMIT_MB = "storage_limit_mb"
        const val RETENTION_DAYS = "retention_days"
    }
}
