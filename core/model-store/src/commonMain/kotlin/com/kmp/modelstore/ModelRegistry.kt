package com.kmp.modelstore

/**
 * Remembers which models are cached and when each was last used.
 *
 * The registry is what makes LRU eviction possible. The file system knows
 * what is on disk; the registry knows how old each file is.
 *
 * A file that is on disk but not in the registry is still usable — the store
 * treats an unknown file as least-recently-used and reclaims it first.
 */
interface ModelRegistry {

    /**
     * Records that [manifest] is cached with the given [sizeBytes].
     */
    suspend fun record(manifest: ModelManifest, sizeBytes: Long, epochMillis: Long)

    /**
     * The time [manifest] was last used, or null if it is not known.
     */
    suspend fun lastUsed(manifest: ModelManifest): Long?

    /**
     * Records that [manifest] was used now.
     */
    suspend fun touch(manifest: ModelManifest, epochMillis: Long)

    /**
     * The size recorded for [manifest], or null if it is not known.
     */
    suspend fun sizeOf(manifest: ModelManifest): Long?

    /**
     * Forgets [manifest].
     */
    suspend fun forget(manifest: ModelManifest)

    /**
     * Forgets every model.
     */
    suspend fun clear()
}
