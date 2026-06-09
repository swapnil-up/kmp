package com.localscribe.transcription

data class WhisperModel(
    val name: String,
    val fileName: String,
    val url: String,
    val fileSizeMb: Int,
) {
    companion object {
        val TINY = WhisperModel(
            name = "Tiny",
            fileName = "ggml-tiny.bin",
            url = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-tiny.bin",
            fileSizeMb = 78,
        )
        val BASE = WhisperModel(
            name = "Base",
            fileName = "ggml-base.bin",
            url = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base.bin",
            fileSizeMb = 148,
        )
        val SMALL = WhisperModel(
            name = "Small",
            fileName = "ggml-small.bin",
            url = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-small.bin",
            fileSizeMb = 488,
        )
        val ALL = listOf(TINY, BASE, SMALL)
    }
}

interface ModelManager {
    fun isDownloaded(model: WhisperModel): Boolean
    fun getModelPath(model: WhisperModel): String?
    fun getAvailableModels(): List<WhisperModel>
    suspend fun download(
        model: WhisperModel,
        onProgress: (Float) -> Unit,
    )
    suspend fun delete(model: WhisperModel)
    suspend fun deleteAll()
}
