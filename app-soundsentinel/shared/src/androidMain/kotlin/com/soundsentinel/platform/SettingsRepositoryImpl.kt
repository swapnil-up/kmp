package com.soundsentinel.platform

import com.soundsentinel.core.Settings
import com.soundsentinel.data.repository.SettingsRepository
import com.soundsentinel.db.SoundSentinelDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SettingsRepositoryImpl(
    private val db: SoundSentinelDatabase,
) : SettingsRepository {

    private val queries get() = db.settingsQueries

    override suspend fun load(): Settings = withContext(Dispatchers.IO) {
        val row = queries.selectOne().executeAsOneOrNull()
        if (row != null) {
            Settings(
                triggerThreshold = row.trigger_threshold.toFloat(),
                releaseThreshold = row.release_threshold.toFloat(),
                tailTimeoutMs = row.tail_timeout_ms,
                preBufferCapacity = row.pre_buffer_capacity.toInt(),
                storageLimitMb = row.storage_limit_mb.toInt(),
                retentionDays = row.retention_days.toInt(),
            )
        } else {
            Settings()
        }
    }

    override suspend fun save(settings: Settings) = withContext(Dispatchers.IO) {
        queries.upsert(
            trigger_threshold = settings.triggerThreshold.toDouble(),
            release_threshold = settings.releaseThreshold.toDouble(),
            tail_timeout_ms = settings.tailTimeoutMs,
            pre_buffer_capacity = settings.preBufferCapacity.toLong(),
            storage_limit_mb = settings.storageLimitMb.toLong(),
            retention_days = settings.retentionDays.toLong(),
        )
        Unit
    }
}
