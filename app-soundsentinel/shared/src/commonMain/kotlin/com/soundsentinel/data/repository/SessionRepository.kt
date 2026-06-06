package com.soundsentinel.data.repository

import com.soundsentinel.core.Session
import com.soundsentinel.core.SessionStatus
import kotlinx.datetime.Instant
import kotlin.uuid.Uuid

interface SessionRepository {
    suspend fun create(session: Session)
    suspend fun getById(id: Uuid): Session?
    suspend fun getActive(): Session?
    suspend fun getAll(): List<Session>
    suspend fun getByStatus(status: SessionStatus): List<Session>
    suspend fun closeSession(id: Uuid, endTime: Instant)
    suspend fun updateStatus(id: Uuid, status: SessionStatus)
    suspend fun deleteById(id: Uuid)
}
