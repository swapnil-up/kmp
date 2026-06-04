package com.localscribe.data

import com.localscribe.db.LocalScribeDatabase
import com.localscribe.db.Transcript
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TranscriptRepository(private val db: LocalScribeDatabase) {

    private val queries = db.transcriptQueries

    suspend fun getAll(): List<Transcript> = withContext(Dispatchers.Default) {
        queries.selectAll().executeAsList()
    }

    suspend fun getById(id: Long): Transcript? = withContext(Dispatchers.Default) {
        queries.selectById(id).executeAsOneOrNull()
    }

    suspend fun insert(
        createdAt: String,
        title: String,
        filename: String,
        transcript: String,
    ): Long = withContext(Dispatchers.Default) {
        queries.insert(createdAt, title, filename, transcript)
        queries.lastInsertId().executeAsOne()
    }

    suspend fun updateTranscript(id: Long, transcript: String) = withContext(Dispatchers.Default) {
        queries.updateTranscript(transcript, id)
    }

    suspend fun updateTitle(id: Long, title: String) = withContext(Dispatchers.Default) {
        queries.updateTitle(title, id)
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.Default) {
        queries.delete(id)
    }
}
