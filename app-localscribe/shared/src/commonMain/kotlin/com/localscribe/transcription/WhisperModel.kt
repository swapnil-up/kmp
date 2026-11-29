package com.localscribe.transcription

import com.kmp.modelstore.ModelManifest
import com.kmp.modelstore.WhisperModels

/**
 * A Whisper model the user can choose from.
 *
 * This is the app's view of a model: a name to show, a size to show, and
 * the manifest that says where to get the file. The download, verification,
 * and caching all belong to `core:model-store`.
 */
data class WhisperModel(
    val name: String,
    val fileName: String,
    val url: String,
    val fileSizeMb: Int,
    /** The manifest the model store downloads and verifies against. */
    val manifest: ModelManifest,
) {
    companion object {
        val TINY = from(WhisperModels.TINY, "Tiny")
        val BASE = from(WhisperModels.BASE, "Base")
        val SMALL = from(WhisperModels.SMALL, "Small")
        val ALL = listOf(TINY, BASE, SMALL)

        /**
         * The model used when the user has not chosen one.
         */
        val DEFAULT = BASE

        /**
         * The model that corresponds to a manifest, if there is one.
         */
        fun fromManifest(manifest: ModelManifest): WhisperModel? =
            ALL.firstOrNull { it.manifest.cacheKey == manifest.cacheKey }

        private fun from(manifest: ModelManifest, name: String) = WhisperModel(
            name = name,
            fileName = manifest.filename,
            url = manifest.url,
            fileSizeMb = (manifest.sizeBytes / (1024 * 1024)).toInt(),
            manifest = manifest,
        )
    }
}
