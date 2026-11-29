package com.localscribe.transcription

import com.kmp.modelstore.ModelStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect

/**
 * A [ModelManager] backed by `core:model-store`.
 *
 * The app's model manager is a thin adapter. The store owns the download
 * protocol, the checksum verification, and the eviction policy; this class
 * only translates between the app's vocabulary and the store's.
 */
class StoreModelManager(
    private val store: ModelStore,
) : ModelManager {

    override suspend fun isDownloaded(model: WhisperModel): Boolean =
        store.getCachedModel(model.manifest) != null

    override suspend fun getModelPath(model: WhisperModel): String? =
        store.getCachedModel(model.manifest)?.path

    override fun getAvailableModels(): List<WhisperModel> = WhisperModel.ALL

    override suspend fun download(
        model: WhisperModel,
        onProgress: (Float) -> Unit,
    ) {
        store.downloadModel(model.manifest).collect { progress ->
            onProgress(progress.fraction)
        }
    }

    override suspend fun delete(model: WhisperModel) {
        store.deleteModel(model.manifest)
    }

    override suspend fun deleteAll() {
        store.deleteAll()
    }
}
