package com.kmp.modelstore

/**
 * The files the store owns.
 *
 * This is an interface rather than direct file access so that the store's
 * behaviour — resume, checksum verification, eviction — can be tested against
 * an in-memory implementation, and so that shared code does not reach for
 * `java.io.File`.
 */
interface ModelFileSystem {

    /**
     * The directory the store keeps its files in.
     */
    val rootDirectory: String

    /**
     * The path of the file for [manifest] once it is complete and verified.
     */
    fun pathFor(manifest: ModelManifest): String

    /**
     * The path of the partial file for [manifest], used while downloading.
     */
    fun partialPathFor(manifest: ModelManifest): String

    /**
     * The size of the partial file, or 0 if there is none.
     *
     * This is the number of bytes already on disk, which is where a resumed
     * download picks up.
     */
    fun partialSize(manifest: ModelManifest): Long

    /**
     * The size of the completed file for [manifest], or 0 if there is none.
     */
    fun completedSize(manifest: ModelManifest): Long

    /**
     * Appends [bytes] to the partial file for [manifest].
     *
     * @return the new size of the partial file.
     */
    suspend fun appendToPartial(manifest: ModelManifest, bytes: ByteArray): Long

    /**
     * Moves the partial file for [manifest] into place, replacing any file
     * that is already there.
     *
     * @throws ModelStoreException if the move fails.
     */
    suspend fun commitPartial(manifest: ModelManifest)

    /**
     * Deletes the partial file for [manifest], if it exists.
     */
    suspend fun deletePartial(manifest: ModelManifest)

    /**
     * Deletes the completed file for [manifest], if it exists.
     *
     * @return true if a file was deleted.
     */
    suspend fun deleteCompleted(manifest: ModelManifest): Boolean

    /**
     * Computes the SHA-256 of the partial file for [manifest], reading it in
     * chunks rather than loading it into memory.
     *
     * Model files are hundreds of megabytes. Hashing one in a single read
     * would exhaust the heap on a mid-range phone.
     *
     * @return the SHA-256 as lowercase hex, or null if there is no partial
     *   file.
     */
    suspend fun hashPartial(manifest: ModelManifest): String?

    /**
     * The files currently in the store, with their sizes.
     *
     * The "last used" time is not here: it belongs to the registry, which
     * is where the store reads it from when it evicts.
     */
    suspend fun listFiles(): List<StoredFile>

    /**
     * The bytes available on the volume that holds the store.
     */
    fun availableSpace(): Long
}

/**
 * A file in the store.
 *
 * @property manifest The manifest the file belongs to.
 * @property path Absolute path of the file.
 * @property sizeBytes Size of the file.
 * @property lastUsedEpochMillis When the file was last used, for LRU
 *   eviction.
 * @property inProgress Whether the file is a partial download rather than a
 *   completed one. A partial file is never evicted.
 */
data class StoredFile(
    val manifest: ModelManifest,
    val path: String,
    val sizeBytes: Long,
    val lastUsedEpochMillis: Long,
    val inProgress: Boolean,
)
