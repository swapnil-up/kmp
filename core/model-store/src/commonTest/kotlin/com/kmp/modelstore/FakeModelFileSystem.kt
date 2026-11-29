package com.kmp.modelstore

/**
 * An in-memory [ModelFileSystem] for the tests.
 *
 * The files are held in maps. The partial file and the completed file are
 * separate, so the behaviour of the store around committing a download is
 * exercised the same way it would be on a real filesystem.
 *
 * The fake remembers which manifests it has seen, so that a stored file can
 * be mapped back to the manifest it belongs to.
 */
class FakeModelFileSystem(
    override val rootDirectory: String = "/fake/models",
    private var available: Long = Long.MAX_VALUE,
) : ModelFileSystem {

    private val partials = mutableMapOf<String, ByteArray>()
    private val completed = mutableMapOf<String, ByteArray>()
    private val knownManifests = mutableMapOf<String, ModelManifest>()

    override fun pathFor(manifest: ModelManifest): String =
        "$rootDirectory/${manifest.filename}"

    override fun partialPathFor(manifest: ModelManifest): String =
        "$rootDirectory/${manifest.filename}.part"

    override fun partialSize(manifest: ModelManifest): Long =
        partials[manifest.cacheKey]?.size?.toLong() ?: 0L

    override fun completedSize(manifest: ModelManifest): Long =
        completed[manifest.cacheKey]?.size?.toLong() ?: 0L

    override suspend fun appendToPartial(manifest: ModelManifest, bytes: ByteArray): Long {
        knownManifests[manifest.cacheKey] = manifest
        val existing = partials[manifest.cacheKey] ?: ByteArray(0)
        partials[manifest.cacheKey] = existing + bytes
        return partials[manifest.cacheKey]!!.size.toLong()
    }

    override suspend fun commitPartial(manifest: ModelManifest) {
        knownManifests[manifest.cacheKey] = manifest
        val bytes = partials[manifest.cacheKey]
            ?: throw ModelStoreException(
                ModelStoreException.Reason.Io,
                "No partial file for ${manifest.id}",
            )
        completed[manifest.cacheKey] = bytes
        partials.remove(manifest.cacheKey)
    }

    override suspend fun deletePartial(manifest: ModelManifest) {
        partials.remove(manifest.cacheKey)
    }

    override suspend fun deleteCompleted(manifest: ModelManifest): Boolean =
        completed.remove(manifest.cacheKey) != null

    override suspend fun hashPartial(manifest: ModelManifest): String? =
        partials[manifest.cacheKey]?.let { sha256(it) }

    override suspend fun listFiles(): List<StoredFile> {
        val files = mutableListOf<StoredFile>()

        completed.forEach { (key, bytes) ->
            val manifest = knownManifests[key] ?: return@forEach
            files.add(
                StoredFile(
                    manifest = manifest,
                    path = pathFor(manifest),
                    sizeBytes = bytes.size.toLong(),
                    lastUsedEpochMillis = 0L,
                    inProgress = false,
                )
            )
        }

        partials.forEach { (key, bytes) ->
            val manifest = knownManifests[key] ?: return@forEach
            files.add(
                StoredFile(
                    manifest = manifest,
                    path = partialPathFor(manifest),
                    sizeBytes = bytes.size.toLong(),
                    lastUsedEpochMillis = 0L,
                    inProgress = true,
                )
            )
        }

        return files
    }

    override fun availableSpace(): Long = available

    fun setAvailableSpace(bytes: Long) {
        available = bytes
    }

    /**
     * The bytes of the completed file for [manifest], or null.
     */
    fun completedBytes(manifest: ModelManifest): ByteArray? = completed[manifest.cacheKey]

    /**
     * The bytes of the partial file for [manifest], or null.
     */
    fun partialBytes(manifest: ModelManifest): ByteArray? = partials[manifest.cacheKey]

    /**
     * Puts a partial file in place, as an interrupted download would.
     */
    fun seedPartial(manifest: ModelManifest, bytes: ByteArray) {
        knownManifests[manifest.cacheKey] = manifest
        partials[manifest.cacheKey] = bytes
    }
}
