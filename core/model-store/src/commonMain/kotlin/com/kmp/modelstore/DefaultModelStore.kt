package com.kmp.modelstore

import com.kmp.platform.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * The default [ModelStore].
 *
 * The download protocol lives here rather than in the platform code, so that
 * every platform gets resuming, checksum verification, and eviction the same
 * way, and so the protocol can be tested without a network.
 *
 * @param fileSystem Where the files live.
 * @param transport How bytes are fetched.
 * @param registry Tracks which models are cached and when they were last used.
 * @param now Supplies the current time, for LRU bookkeeping. Injected so the
 *   tests do not depend on a real clock.
 */
class DefaultModelStore(
    private val fileSystem: ModelFileSystem,
    private val transport: Transport,
    private val registry: ModelRegistry,
    private val now: () -> Long,
) : ModelStore {

    override suspend fun ensureModel(manifest: ModelManifest): ModelDownload {
        val cached = getCachedModel(manifest)
        if (cached != null) {
            registry.touch(manifest, now())
            return ModelDownload(
                manifest = manifest,
                path = cached.path,
                bytes = cached.sizeBytes,
                resumed = false,
            )
        }

        var resumed = false
        download(manifest) { progress ->
            resumed = progress.resumed
        }

        return ModelDownload(
            manifest = manifest,
            path = fileSystem.pathFor(manifest),
            bytes = manifest.sizeBytes,
            resumed = resumed,
        )
    }

    override fun downloadModel(manifest: ModelManifest): Flow<ModelDownloadProgress> = flow {
        val cached = getCachedModel(manifest)
        if (cached != null) {
            registry.touch(manifest, now())
            emit(
                ModelDownloadProgress(
                    manifest = manifest,
                    bytesDownloaded = cached.sizeBytes,
                    totalBytes = manifest.sizeBytes,
                    resumed = false,
                )
            )
            return@flow
        }

        download(manifest) { progress -> emit(progress) }
    }

    /**
     * Downloads [manifest], reporting each progress update to [onProgress].
     *
     * The flow-based and the direct API share this so that resuming,
     * verification, and the failure handling cannot drift apart.
     */
    private suspend fun download(
        manifest: ModelManifest,
        onProgress: suspend (ModelDownloadProgress) -> Unit,
    ) {
        // A partial file from an interrupted download is where the new
        // download starts. If the manifest changed, the partial file belongs
        // to a different file and has to go.
        var offset = fileSystem.partialSize(manifest)
        if (offset > manifest.sizeBytes) {
            // The partial file is larger than the whole file. It cannot be a
            // prefix of it, so it is corrupt.
            fileSystem.deletePartial(manifest)
            offset = 0
        }

        val resumed = offset > 0
        if (resumed) {
            Log.i(TAG, "Resuming ${manifest.id} at $offset of ${manifest.sizeBytes} bytes")
        }

        var downloaded = offset

        while (downloaded < manifest.sizeBytes) {
            val range = ByteRange(offset = downloaded, length = manifest.sizeBytes - downloaded)

            // The bytes are written to the partial file as they arrive rather
            // than being collected in memory. Model files are hundreds of
            // megabytes; holding one in a buffer would exhaust the heap on a
            // mid-range phone.
            var received = 0L

            // A server that ignores the range request sends the whole file
            // from the start. The bytes before the requested offset have to
            // be dropped. How many is known only once the response headers
            // arrive, so the transport tells the store and the store decides.
            var skipBytes = 0L

            val response = try {
                transport.fetchRange(
                    url = manifest.url,
                    range = range,
                    onChunk = { bytes, length ->
                        // A 200 response starts at byte zero, so the bytes
                        // before the requested offset have to be dropped.
                        val usable = if (skipBytes > 0L) {
                            val drop = minOf(skipBytes, length.toLong()).toInt()
                            skipBytes -= drop
                            if (drop >= length) return@fetchRange
                            bytes.copyOfRange(drop, length)
                        } else {
                            bytes
                        }

                        if (usable.isEmpty()) return@fetchRange

                        // The manifest says how big the file is. Bytes past
                        // that are not written: a server that sends more is
                        // not something to put on disk.
                        val room = manifest.sizeBytes - downloaded
                        val take = minOf(room, usable.size.toLong()).toInt()
                        if (take <= 0) return@fetchRange

                        // The chunk is copied because the transport reuses
                        // its buffer: the next chunk would overwrite it.
                        val chunk = usable.copyOfRange(0, take)

                        downloaded = fileSystem.appendToPartial(manifest, chunk)
                        received += chunk.size

                        onProgress(
                            ModelDownloadProgress(
                                manifest = manifest,
                                bytesDownloaded = downloaded,
                                totalBytes = manifest.sizeBytes,
                                resumed = resumed,
                            )
                        )
                    },
                    onStatus = { status ->
                        // The server ignored the range request and is sending
                        // the whole file. The bytes already on disk are a
                        // prefix of it, so they are dropped rather than
                        // written twice.
                        if (status == 200 && downloaded > 0) {
                            skipBytes = downloaded
                        }
                    },
                )
            } catch (e: PartialDeliveryException) {
                // The connection died partway through the response. Whatever
                // arrived is already on disk, so the next attempt resumes
                // from there instead of starting over.
                throw ModelStoreException(
                    ModelStoreException.Reason.Network,
                    "Download of ${manifest.id} failed after ${e.delivered} bytes: ${e.message}",
                    e,
                )
            }

            when (response.status) {
                // The server ignored the range request and sent the whole
                // file. The bytes that were already on disk were skipped
                // when they arrived, so the file is complete if the loop
                // ends here. If it does not, the server's file is shorter
                // than the manifest says, and starting over would not help.
                200 -> Unit

                206 -> Unit

                else -> throw ModelStoreException(
                    ModelStoreException.Reason.Network,
                    "Download of ${manifest.id} failed with HTTP ${response.status}",
                )
            }

            if (received == 0L) {
                // The server said how big the file is. If that is smaller
                // than the manifest says, the catalog is wrong about the
                // file, and retrying will not help.
                if (response.totalSize in 1 until manifest.sizeBytes) {
                    fileSystem.deletePartial(manifest)
                    throw ModelStoreException(
                        ModelStoreException.Reason.SizeMismatch,
                        "The server has ${response.totalSize} bytes of ${manifest.id}, " +
                            "but the manifest says ${manifest.sizeBytes}",
                    )
                }

                throw ModelStoreException(
                    ModelStoreException.Reason.Network,
                    "Download of ${manifest.id} returned no data at offset $downloaded",
                )
            }

            // A server that ignores ranges sends the whole file every time.
            // If it is shorter than the manifest says, asking again would
            // return the same short file, so the download stops here rather
            // than looping forever.
            if (response.status == 200 && response.totalSize in 1 until manifest.sizeBytes) {
                fileSystem.deletePartial(manifest)
                throw ModelStoreException(
                    ModelStoreException.Reason.SizeMismatch,
                    "The server has ${response.totalSize} bytes of ${manifest.id}, " +
                        "but the manifest says ${manifest.sizeBytes}",
                )
            }
        }

        verify(manifest)
        fileSystem.commitPartial(manifest)
        registry.record(manifest, manifest.sizeBytes, now())

        Log.i(TAG, "Downloaded ${manifest.id} (${manifest.sizeBytes} bytes, resumed=$resumed)")

        onProgress(
            ModelDownloadProgress(
                manifest = manifest,
                bytesDownloaded = manifest.sizeBytes,
                totalBytes = manifest.sizeBytes,
                resumed = resumed,
            )
        )
    }

    /**
     * Checks the downloaded file against the manifest.
     *
     * Both the size and the checksum are checked. The size is a cheap check
     * that catches a truncated download; the checksum catches a corrupted one.
     *
     * This runs before the file is committed, so it inspects the partial
     * file. A file that fails the check is deleted rather than left behind —
     * a corrupt model that looks complete is worse than no model, because
     * the engine would try to load it and fail in a way the user cannot
     * act on.
     */
    private suspend fun verify(manifest: ModelManifest) {
        val actualSize = fileSystem.partialSize(manifest)
        if (actualSize != manifest.sizeBytes) {
            fileSystem.deletePartial(manifest)
            throw ModelStoreException(
                ModelStoreException.Reason.SizeMismatch,
                "Downloaded ${manifest.id} is $actualSize bytes, expected ${manifest.sizeBytes}",
            )
        }

        val digest = fileSystem.hashPartial(manifest)
        if (digest == null || !digest.equals(manifest.sha256, ignoreCase = true)) {
            fileSystem.deletePartial(manifest)
            throw ModelStoreException(
                ModelStoreException.Reason.ChecksumMismatch,
                "Downloaded ${manifest.id} has checksum $digest, expected ${manifest.sha256}",
            )
        }
    }

    override suspend fun getCachedModel(manifest: ModelManifest): CachedModel? {
        val size = fileSystem.completedSize(manifest)
        if (size <= 0L) return null

        // The registry knows when the file was last used. A file that is on
        // disk but not in the registry — because the app was reinstalled, or
        // the registry was cleared — is still usable.
        val lastUsed = registry.lastUsed(manifest) ?: 0L
        return CachedModel(
            manifest = manifest,
            path = fileSystem.pathFor(manifest),
            sizeBytes = size,
            lastUsedEpochMillis = lastUsed,
        )
    }

    override suspend fun deleteModel(manifest: ModelManifest): Boolean {
        val removed = fileSystem.deleteCompleted(manifest)
        fileSystem.deletePartial(manifest)
        registry.forget(manifest)
        return removed
    }

    override suspend fun deleteAll(): Int {
        val files = fileSystem.listFiles()
        var removed = 0
        files.forEach { file ->
            if (fileSystem.deleteCompleted(file.manifest)) removed++
            fileSystem.deletePartial(file.manifest)
            registry.forget(file.manifest)
        }
        return removed
    }

    override suspend fun evictIfNeeded(maxBytes: Long): Long {
        val files = fileSystem.listFiles()
        var used = files.filter { !it.inProgress }.sumOf { it.sizeBytes }

        if (used <= maxBytes) return 0

        // Least recently used first. The registry holds the "last used"
        // time; the file system only knows what is on disk. A file that is
        // not in the registry has never been used, so it goes first.
        val candidates = files
            .filter { !it.inProgress && it.sizeBytes > 0 }
            .map { file ->
                file.copy(lastUsedEpochMillis = registry.lastUsed(file.manifest) ?: 0L)
            }
            .sortedBy { it.lastUsedEpochMillis }

        var reclaimed = 0L
        for (file in candidates) {
            if (used <= maxBytes) break
            if (fileSystem.deleteCompleted(file.manifest)) {
                registry.forget(file.manifest)
                used -= file.sizeBytes
                reclaimed += file.sizeBytes
                Log.i(TAG, "Evicted ${file.manifest.id}, reclaimed ${file.sizeBytes} bytes")
            }
        }
        return reclaimed
    }

    override val availableSpace: Long
        get() = fileSystem.availableSpace()

    override suspend fun usedSpace(): Long =
        fileSystem.listFiles()
            .filter { !it.inProgress }
            .sumOf { it.sizeBytes }

    private companion object {
        const val TAG = "ModelStore"
    }
}
