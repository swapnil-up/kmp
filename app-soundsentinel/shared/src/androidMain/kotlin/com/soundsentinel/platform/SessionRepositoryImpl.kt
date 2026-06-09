package com.soundsentinel.platform

import com.soundsentinel.core.Session
import com.soundsentinel.core.SessionMode
import com.soundsentinel.core.SessionStatus
import com.soundsentinel.data.repository.SessionRepository
import com.soundsentinel.db.SoundSentinelDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class SessionRepositoryImpl(database: SoundSentinelDatabase) : SessionRepository {

    private val queries = database.sessionQueries

    override suspend fun create(session: Session) {
        withContext(Dispatchers.IO) {
            queries.insert(
                id = session.id.toString(),
                start_time = session.startTime.toEpochMilliseconds(),
                status = session.status.name,
                label = session.label,
                mode = session.mode.name,
            )
        }
    }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun getById(id: Uuid): Session? = withContext(Dispatchers.IO) {
        queries.selectById(id.toString()).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun getActive(): Session? = withContext(Dispatchers.IO) {
        queries.selectActive().executeAsOneOrNull()?.toDomain()
    }

    override suspend fun getAll(): List<Session> = withContext(Dispatchers.IO) {
        queries.selectAll().executeAsList().map { it.toDomain() }
    }

    override suspend fun getByStatus(status: SessionStatus): List<Session> = withContext(Dispatchers.IO) {
        queries.selectByStatus(status.name).executeAsList().map { it.toDomain() }
    }

    override suspend fun closeSession(id: Uuid, endTime: Instant) {
        withContext(Dispatchers.IO) {
            queries.closeSession(end_time = endTime.toEpochMilliseconds(), id = id.toString())
        }
    }

    override suspend fun updateStatus(id: Uuid, status: SessionStatus) {
        withContext(Dispatchers.IO) {
            queries.updateStatus(status = status.name, id = id.toString())
        }
    }

    override suspend fun deleteById(id: Uuid) {
        withContext(Dispatchers.IO) {
            queries.deleteById(id.toString())
        }
    }
}

@OptIn(ExperimentalUuidApi::class)
private fun com.soundsentinel.db.Session.toDomain(): Session = Session(
    id = Uuid.parse(id),
    startTime = Instant.fromEpochMilliseconds(start_time),
    endTime = end_time?.let { Instant.fromEpochMilliseconds(it) },
    status = SessionStatus.valueOf(status),
    label = label,
    mode = SessionMode.valueOf(mode),
)
