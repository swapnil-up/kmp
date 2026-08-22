package com.localscribe.data

import com.kmp.platform.IoDispatcher
import com.localscribe.db.LocalScribeDatabase
import com.localscribe.db.Transcript
import com.localscribe.domain.TranscriptModel
import com.localscribe.domain.TranscriptRepository
import kotlinx.coroutines.withContext

class SqlDelightTranscriptRepository(private val db: LocalScribeDatabase) : TranscriptRepository {

    private val queries = db.transcriptQueries

    override suspend fun getAll(): List<TranscriptModel> = withContext(IoDispatcher) {
        queries.selectAll().executeAsList().map { it.toModel() }
    }

    override suspend fun getById(id: Long): TranscriptModel? = withContext(IoDispatcher) {
        queries.selectById(id).executeAsOneOrNull()?.toModel()
    }

    override suspend fun insert(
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

    override suspend fun updateTranscript(id: Long, transcript: String) {
        withContext(IoDispatcher) {
            queries.updateTranscript(transcript, id)
        }
    }

    override suspend fun updateTitle(id: Long, title: String) {
        withContext(IoDispatcher) {
            queries.updateTitle(title, id)
        }
    }

    override suspend fun delete(id: Long) {
        withContext(IoDispatcher) {
            queries.delete(id)
        }
    }
}

private fun Transcript.toModel() = TranscriptModel(
    id = id,
    createdAt = created_at,
    title = title,
    filename = filename,
    transcript = transcript,
)
