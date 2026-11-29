package com.kmp.modelstore

/**
 * A downloadable model file: where to get it, how big it is, and how to know
 * what arrived is the right thing.
 *
 * A manifest is the single source of truth for a model. It states the
 * identity of the file (`id`, `version`), where to fetch it (`url`), and how
 * to verify it (`sha256`, `sizeBytes`). Two manifests that differ only in
 * `version` are different files, so an updated model does not silently reuse
 * a stale download.
 *
 * @property id Stable identifier for the model, e.g. `"whisper-tiny"`. Used as
 *   the key in the download registry, so it must not change between versions.
 * @property version Version of the model file. A change to this means the file
 *   at [url] is different and the cached copy is stale.
 * @property url Where the file is downloaded from. Must be reachable without
 *   authentication.
 * @property sha256 Lowercase hex SHA-256 of the complete file. Verified after
 *   download; a mismatch discards the file.
 * @property sizeBytes Exact size of the file in bytes. Used for the progress
 *   bar and for the eviction arithmetic.
 * @property filename Name the file is stored under on disk.
 */
data class ModelManifest(
    val id: String,
    val version: String,
    val url: String,
    val sha256: String,
    val sizeBytes: Long,
    val filename: String,
) {
    init {
        require(id.isNotBlank()) { "id must not be blank" }
        require(version.isNotBlank()) { "version must not be blank" }
        require(url.isNotBlank()) { "url must not be blank" }
        require(filename.isNotBlank()) { "filename must not be blank" }
        require(sizeBytes > 0) { "sizeBytes must be positive, was $sizeBytes" }
        require(sha256.matches(HEX_256)) {
            "sha256 must be 64 lowercase hex characters, was '$sha256'"
        }
    }

    /**
     * The key that identifies this exact file in the download registry.
     *
     * The version is part of the key so that a new version of a model does not
     * collide with the old one in the registry or the cache.
     */
    val cacheKey: String get() = "$id@$version"

    private companion object {
        val HEX_256 = Regex("[0-9a-f]{64}")
    }
}
