package com.localscribe.data

import com.localscribe.IoDispatcher
import com.localscribe.db.LocalScribeDatabase
import com.localscribe.db.Transcript
import com.localscribe.domain.TranscriptModel
import kotlinx.coroutines.withContext

class TranscriptRepository(private val db: LocalScribeDatabase) {

    private val queries = db.transcriptQueries

    suspend fun getAll(): List<TranscriptModel> = withContext(IoDispatcher) {
        queries.selectAll().executeAsList().map { it.toModel() }
    }

    suspend fun getById(id: Long): TranscriptModel? = withContext(IoDispatcher) {
        queries.selectById(id).executeAsOneOrNull()?.toModel()
    }

    suspend fun insert(
        createdAt: String,
        title: String,
        filename: String,
        transcript: String,
    ): Long = withContext(IoDispatcher) {
        var id = 0L
        queries.transaction {
            queries.insert(createdAt, title, filename, transcript)
            id = queries.lastInsertId().executeAsOne()
        }
        id
    }

    suspend fun updateTranscript(id: Long, transcript: String) = withContext(IoDispatcher) {
        queries.updateTranscript(transcript, id)
    }

    suspend fun updateTitle(id: Long, title: String) = withContext(IoDispatcher) {
        queries.updateTitle(title, id)
    }

    suspend fun delete(id: Long) = withContext(IoDispatcher) {
        queries.delete(id)
    }
}

private fun Transcript.toModel() = TranscriptModel(
    id = id,
    createdAt = created_at,
    title = title,
    filename = filename,
    transcript = transcript,
)
