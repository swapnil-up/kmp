package com.soundsentinel.platform

import com.soundsentinel.core.AudioClip
import com.soundsentinel.core.AudioFormat
import com.soundsentinel.core.ClipStatus
import com.soundsentinel.data.repository.AudioClipRepository
import com.soundsentinel.db.SoundSentinelDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class AudioClipRepositoryImpl(database: SoundSentinelDatabase) : AudioClipRepository {

    private val queries = database.audioClipQueries

    override suspend fun create(clip: AudioClip) {
        withContext(Dispatchers.IO) {
            queries.insert(
                id = clip.id.toString(),
                session_id = clip.sessionId.toString(),
                path = clip.path,
                format = clip.format.name,
                sample_rate = clip.sampleRate.toLong(),
                channels = clip.channels.toLong(),
                bits_per_sample = clip.bitsPerSample.toLong(),
                duration_ms = clip.durationMs,
                status = clip.status.name,
                created_at = clip.createdAt.toEpochMilliseconds(),
            )
        }
    }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun getById(id: Uuid): AudioClip? = withContext(Dispatchers.IO) {
        queries.selectById(id.toString()).executeAsOneOrNull()?.toDomain()
    }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun getBySession(sessionId: Uuid): List<AudioClip> = withContext(Dispatchers.IO) {
        queries.selectBySession(sessionId.toString()).executeAsList().map { it.toDomain() }
    }

    override suspend fun getAll(): List<AudioClip> = withContext(Dispatchers.IO) {
        queries.selectAll().executeAsList().map { it.toDomain() }
    }

    override suspend fun getByStatus(status: ClipStatus): List<AudioClip> = withContext(Dispatchers.IO) {
        queries.selectByStatus(status.name).executeAsList().map { it.toDomain() }
    }

    override suspend fun getPending(): List<AudioClip> = withContext(Dispatchers.IO) {
        queries.selectPending().executeAsList().map { it.toDomain() }
    }

    override suspend fun updateStatus(id: Uuid, status: ClipStatus) {
        withContext(Dispatchers.IO) {
            queries.updateStatus(status = status.name, id = id.toString())
        }
    }

    override suspend fun complete(id: Uuid, durationMs: Long, status: ClipStatus) {
        withContext(Dispatchers.IO) {
            queries.updateDurationAndStatus(
                duration_ms = durationMs,
                status = status.name,
                id = id.toString(),
            )
        }
    }

    override suspend fun updatePath(id: Uuid, path: String, status: ClipStatus) {
        withContext(Dispatchers.IO) {
            queries.updatePathAndStatus(
                path = path,
                status = status.name,
                id = id.toString(),
            )
        }
    }

    override suspend fun deleteById(id: Uuid) {
        withContext(Dispatchers.IO) {
            queries.deleteById(id.toString())
        }
    }

    override suspend fun deleteBySession(sessionId: Uuid) {
        withContext(Dispatchers.IO) {
            queries.deleteBySession(sessionId.toString())
        }
    }
}

@OptIn(ExperimentalUuidApi::class)
private fun com.soundsentinel.db.AudioClip.toDomain(): AudioClip = AudioClip(
    id = Uuid.parse(id),
    sessionId = Uuid.parse(session_id),
    path = path,
    format = AudioFormat.valueOf(format),
    sampleRate = sample_rate.toInt(),
    channels = channels.toInt(),
    bitsPerSample = bits_per_sample.toInt(),
    durationMs = duration_ms,
    status = ClipStatus.valueOf(status),
    createdAt = Instant.fromEpochMilliseconds(created_at),
)
