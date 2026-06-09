package com.soundsentinel.data.repository

import com.soundsentinel.core.AudioClip
import com.soundsentinel.core.ClipStatus
import kotlin.uuid.Uuid

interface AudioClipRepository {
    suspend fun create(clip: AudioClip)
    suspend fun getAll(): List<AudioClip>
    suspend fun getById(id: Uuid): AudioClip?
    suspend fun getBySession(sessionId: Uuid): List<AudioClip>
    suspend fun getByStatus(status: ClipStatus): List<AudioClip>
    suspend fun getPending(): List<AudioClip>
    suspend fun updateStatus(id: Uuid, status: ClipStatus)
    suspend fun complete(id: Uuid, durationMs: Long, status: ClipStatus = ClipStatus.COMPLETED)
    suspend fun updatePath(id: Uuid, path: String, status: ClipStatus)
    suspend fun deleteById(id: Uuid)
    suspend fun deleteBySession(sessionId: Uuid)
}
