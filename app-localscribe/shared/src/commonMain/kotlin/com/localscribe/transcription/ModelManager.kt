package com.localscribe.transcription

/**
 * The app's view of the model store.
 *
 * The interface stays small on purpose. Everything behind it — downloading,
 * resuming, verifying the checksum, deciding what to evict — belongs to
 * `core:model-store`, so the app does not have to know how a model file
 * gets onto the device.
 */
interface ModelManager {
    /**
     * Whether the model is downloaded and ready to use.
     */
    suspend fun isDownloaded(model: WhisperModel): Boolean

    /**
     * The path of the downloaded model, or null if it is not downloaded.
     */
    suspend fun getModelPath(model: WhisperModel): String?

    /**
     * The models the user can choose from.
     */
    fun getAvailableModels(): List<WhisperModel>

    /**
     * Downloads the model, reporting progress as it goes.
     *
     * The progress is a fraction between 0 and 1. A download that is
     * interrupted is resumed the next time it is asked for.
     */
    suspend fun download(
        model: WhisperModel,
        onProgress: (Float) -> Unit,
    )

    /**
     * Removes the downloaded model.
     */
    suspend fun delete(model: WhisperModel)

    /**
     * Removes every downloaded model.
     */
    suspend fun deleteAll()
}
