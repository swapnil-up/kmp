package com.localscribe.domain

interface TranscriptRepository {
    suspend fun getAll(): List<TranscriptModel>
    suspend fun getById(id: Long): TranscriptModel?
    suspend fun insert(
        createdAt: String,
        title: String,
        filename: String,
        transcript: String,
    ): Long
    suspend fun updateTranscript(id: Long, transcript: String)
    suspend fun updateTitle(id: Long, title: String)
    suspend fun delete(id: Long)
}
