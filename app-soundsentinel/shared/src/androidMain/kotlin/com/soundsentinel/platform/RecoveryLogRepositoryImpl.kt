package com.soundsentinel.platform

import com.soundsentinel.data.repository.RecoveryLogEntry
import com.soundsentinel.data.repository.RecoveryLogRepository
import com.soundsentinel.db.SoundSentinelDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class RecoveryLogRepositoryImpl(database: SoundSentinelDatabase) : RecoveryLogRepository {

    private val queries = database.recoveryLogQueries

    override suspend fun log(clipId: Uuid, event: String) = withContext(Dispatchers.IO) {
        queries.insert(
            id = Uuid.random().toString(),
            clip_id = clipId.toString(),
            event = event,
            timestamp = Clock.System.now().toEpochMilliseconds(),
        )
        Unit
    }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun getByClip(clipId: Uuid): List<RecoveryLogEntry> = withContext(Dispatchers.IO) {
        queries.selectByClip(clipId.toString()).executeAsList().map { it.toDomain() }
    }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun getAll(): List<RecoveryLogEntry> = withContext(Dispatchers.IO) {
        queries.selectAll().executeAsList().map { it.toDomain() }
    }

    override suspend fun deleteByClip(clipId: Uuid) = withContext(Dispatchers.IO) {
        queries.deleteByClip(clipId.toString())
        Unit
    }
}

@OptIn(ExperimentalUuidApi::class)
private fun com.soundsentinel.db.RecoveryLog.toDomain(): RecoveryLogEntry = RecoveryLogEntry(
    id = Uuid.parse(id),
    clipId = Uuid.parse(clip_id),
    event = event,
    timestamp = Instant.fromEpochMilliseconds(timestamp),
)
