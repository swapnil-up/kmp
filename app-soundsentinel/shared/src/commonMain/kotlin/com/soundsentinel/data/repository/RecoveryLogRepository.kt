package com.soundsentinel.data.repository

import kotlinx.datetime.Instant
import kotlin.uuid.Uuid

data class RecoveryLogEntry(
    val id: Uuid,
    val clipId: Uuid,
    val event: String,
    val timestamp: Instant,
)

interface RecoveryLogRepository {
    suspend fun log(clipId: Uuid, event: String)
    suspend fun getByClip(clipId: Uuid): List<RecoveryLogEntry>
    suspend fun getAll(): List<RecoveryLogEntry>
    suspend fun deleteByClip(clipId: Uuid)
}
