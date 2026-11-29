package com.kmp.modelstore

import kotlinx.coroutines.flow.Flow

/**
 * The outcome of a download.
 *
 * @property manifest The model that was downloaded.
 * @property path Absolute path of the verified file on disk.
 * @property bytes The number of bytes written. Equals `manifest.sizeBytes`
 *   for a complete download.
 * @property resumed Whether the download continued from a partial file rather
 *   than starting from zero.
 */
data class ModelDownload(
    val manifest: ModelManifest,
    val path: String,
    val bytes: Long,
    val resumed: Boolean,
)

/**
 * Progress of an in-flight download.
 *
 * @property manifest The model being downloaded.
 * @property bytesDownloaded Bytes received so far. On a resumed download this
 *   includes the bytes recovered from the partial file.
 * @property totalBytes The expected total, from the manifest.
 * @property resumed Whether this attempt continued a partial download.
 */
data class ModelDownloadProgress(
    val manifest: ModelManifest,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val resumed: Boolean,
) {
    /** Progress in the range 0.0 to 1.0, or 0.0 when the total is unknown. */
    val fraction: Float
        get() = if (totalBytes > 0) {
            (bytesDownloaded.toDouble() / totalBytes.toDouble()).coerceIn(0.0, 1.0).toFloat()
        } else {
            0f
        }
}

/**
 * A cached model that is ready to use.
 *
 * @property manifest The manifest the file was verified against.
 * @property path Absolute path of the file on disk.
 * @property sizeBytes Size of the file on disk.
 * @property lastUsedEpochMillis When the file was last read, for LRU
 *   eviction. The caller supplies the clock, so the value is meaningful in
 *   whatever unit the caller uses.
 */
data class CachedModel(
    val manifest: ModelManifest,
    val path: String,
    val sizeBytes: Long,
    val lastUsedEpochMillis: Long,
)

/**
 * Stores model files on disk: downloads them, verifies them, keeps them, and
 * reclaims space when asked.
 *
 * A store owns the lifecycle of model files. Callers ask for a manifest and
 * get back a path they can hand to an inference engine.
 *
 * Implementations are expected to be safe to call from multiple coroutines.
 */
interface ModelStore {

    /**
     * Returns the file for [manifest], downloading it if it is not already
     * cached.
     *
     * If the file is already cached and verified, this returns without
     * touching the network. Otherwise the file is downloaded, its SHA-256 is
     * checked, and only then is it published under its final name.
     *
     * A download that is interrupted leaves a partial file behind, which the
     * next call resumes rather than starting again.
     *
     * @throws ModelStoreException if the download fails, the checksum does not
     *   match, or there is not enough space.
     */
    suspend fun ensureModel(manifest: ModelManifest): ModelDownload

    /**
     * Returns the cached file for [manifest] without downloading anything, or
     * `null` if it is not cached.
     *
     * The returned file is not re-verified on every call — the checksum was
     * checked when the file was downloaded, and re-hashing hundreds of
     * megabytes on each lookup would make the cache pointless.
     */
    suspend fun getCachedModel(manifest: ModelManifest): CachedModel?

    /**
     * Downloads [manifest], reporting progress as it goes.
     *
     * This is [ensureModel] with a progress stream. The flow emits
     * intermediate progress and completes with the finished download.
     */
    fun downloadModel(manifest: ModelManifest): Flow<ModelDownloadProgress>

    /**
     * Removes the cached file for [manifest], if any.
     *
     * @return true if a file was removed.
     */
    suspend fun deleteModel(manifest: ModelManifest): Boolean

    /**
     * Removes every cached model.
     *
     * @return the number of files removed.
     */
    suspend fun deleteAll(): Int

    /**
     * Reclaims space until the cached models fit within [maxBytes].
     *
     * Files are evicted least-recently-used first. A file that is currently
     * being downloaded is never evicted.
     *
     * @return the number of bytes reclaimed.
     */
    suspend fun evictIfNeeded(maxBytes: Long): Long

    /**
     * The bytes available for new downloads.
     *
     * This is the free space on the volume that holds the store, which is not
     * necessarily the free space on the whole device.
     */
    val availableSpace: Long

    /**
     * The bytes currently occupied by cached models.
     */
    suspend fun usedSpace(): Long
}
