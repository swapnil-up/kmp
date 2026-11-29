package com.kmp.modelstore

/**
 * An in-memory [ModelRegistry].
 */
class FakeModelRegistry : ModelRegistry {

    private val sizes = mutableMapOf<String, Long>()
    private val used = mutableMapOf<String, Long>()

    override suspend fun record(manifest: ModelManifest, sizeBytes: Long, epochMillis: Long) {
        sizes[manifest.cacheKey] = sizeBytes
        used[manifest.cacheKey] = epochMillis
    }

    override suspend fun lastUsed(manifest: ModelManifest): Long? = used[manifest.cacheKey]

    override suspend fun touch(manifest: ModelManifest, epochMillis: Long) {
        used[manifest.cacheKey] = epochMillis
    }

    override suspend fun sizeOf(manifest: ModelManifest): Long? = sizes[manifest.cacheKey]

    override suspend fun forget(manifest: ModelManifest) {
        sizes.remove(manifest.cacheKey)
        used.remove(manifest.cacheKey)
    }

    override suspend fun clear() {
        sizes.clear()
        used.clear()
    }
}
