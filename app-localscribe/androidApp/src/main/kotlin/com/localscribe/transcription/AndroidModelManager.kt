package com.localscribe.transcription

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

class AndroidModelManager(
    private val context: Context,
) : ModelManager {

    private val modelsDir: File
        get() = File(context.filesDir, "models").also { mkdirs(it) }

    private fun mkdirs(file: File) {
        if (!file.exists()) file.mkdirs()
    }

    override fun isDownloaded(model: WhisperModel): Boolean {
        return File(modelsDir, model.fileName).exists()
    }

    override fun getModelPath(model: WhisperModel): String? {
        val file = File(modelsDir, model.fileName)
        return if (file.exists()) file.absolutePath else null
    }

    override fun getAvailableModels(): List<WhisperModel> = WhisperModel.ALL

    override suspend fun download(
        model: WhisperModel,
        onProgress: (Float) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val tempFile = File(modelsDir, model.fileName + ".tmp")
        tempFile.delete()

        val url = URL(model.url)
        val connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.connect()

        val totalSize = connection.contentLengthLong
        val input = connection.inputStream
        val output = FileOutputStream(tempFile)
        val buffer = ByteArray(8192)
        var bytesRead: Int
        var totalRead = 0L

        try {
            while (input.read(buffer).also { bytesRead = it } != -1) {
                output.write(buffer, 0, bytesRead)
                totalRead += bytesRead
                if (totalSize > 0) {
                    onProgress(totalRead.toFloat() / totalSize)
                }
            }
        } finally {
            output.close()
            input.close()
            connection.disconnect()
        }

        val finalFile = File(modelsDir, model.fileName)
        finalFile.delete()
        tempFile.renameTo(finalFile)
        Unit
    }

    override suspend fun delete(model: WhisperModel) = withContext(Dispatchers.IO) {
        File(modelsDir, model.fileName).delete()
        File(modelsDir, model.fileName + ".tmp").delete()
        Unit
    }

    override suspend fun deleteAll() = withContext(Dispatchers.IO) {
        modelsDir.listFiles()?.forEach { it.delete() }
        Unit
    }
}
