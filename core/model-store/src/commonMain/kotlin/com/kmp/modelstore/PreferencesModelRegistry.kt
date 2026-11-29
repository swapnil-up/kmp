package com.kmp.modelstore

import com.kmp.preferences.Preferences

/**
 * A [ModelRegistry] backed by key-value preferences.
 *
 * The registry is deliberately small: a handful of models, each with a
 * timestamp and a size. Storing them as preferences means no database
 * migration is needed when a model is added or removed.
 */
class PreferencesModelRegistry(
    private val preferences: Preferences,
) : ModelRegistry {

    override suspend fun record(manifest: ModelManifest, sizeBytes: Long, epochMillis: Long) {
        preferences.putLong(sizeKey(manifest), sizeBytes)
        preferences.putLong(usedKey(manifest), epochMillis)
    }

    override suspend fun lastUsed(manifest: ModelManifest): Long? =
        if (preferences.contains(usedKey(manifest))) {
            preferences.getLong(usedKey(manifest), 0L)
        } else {
            null
        }

    override suspend fun touch(manifest: ModelManifest, epochMillis: Long) {
        preferences.putLong(usedKey(manifest), epochMillis)
    }

    override suspend fun sizeOf(manifest: ModelManifest): Long? =
        if (preferences.contains(sizeKey(manifest))) {
            preferences.getLong(sizeKey(manifest), 0L)
        } else {
            null
        }

    override suspend fun forget(manifest: ModelManifest) {
        preferences.remove(sizeKey(manifest))
        preferences.remove(usedKey(manifest))
    }

    override suspend fun clear() {
        preferences.clear()
    }

    private fun sizeKey(manifest: ModelManifest) = "$PREFIX_SIZE${manifest.cacheKey}"

    private fun usedKey(manifest: ModelManifest) = "$PREFIX_USED${manifest.cacheKey}"

    private companion object {
        const val PREFIX_SIZE = "model.size."
        const val PREFIX_USED = "model.used."
    }
}
