package com.kmp.modelstore

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.security.MessageDigest

/**
 * A [ModelFileSystem] backed by the app's private files directory.
 *
 * The files live under `filesDir/models`, which is private to the app and is
 * not scanned by the media store, and is removed when the app is uninstalled.
 */
class AndroidModelFileSystem(
    filesDirectory: String,
    private val availableSpaceBytes: () -> Long,
) : ModelFileSystem {

    private val modelsDirectory = File(filesDirectory, MODELS_DIRECTORY)

    override val rootDirectory: String
        get() = modelsDirectory.absolutePath

    override fun pathFor(manifest: ModelManifest): String =
        File(modelsDirectory, manifest.filename).absolutePath

    override fun partialPathFor(manifest: ModelManifest): String =
        File(modelsDirectory, "${manifest.filename}.part").absolutePath

    override fun partialSize(manifest: ModelManifest): Long {
        val file = File(partialPathFor(manifest))
        return if (file.exists()) file.length() else 0L
    }

    override fun completedSize(manifest: ModelManifest): Long {
        val file = File(pathFor(manifest))
        return if (file.exists()) file.length() else 0L
    }

    override suspend fun appendToPartial(manifest: ModelManifest, bytes: ByteArray): Long {
        ensureDirectory()
        val file = File(partialPathFor(manifest))
        return try {
            FileOutputStream(file, true).use { it.write(bytes) }
            file.length()
        } catch (e: IOException) {
            throw ModelStoreException(
                ModelStoreException.Reason.Io,
                "Could not write ${manifest.filename}: ${e.message}",
                e,
            )
        }
    }

    override suspend fun commitPartial(manifest: ModelManifest) {
        val partial = File(partialPathFor(manifest))
        val target = File(pathFor(manifest))

        if (!partial.exists()) {
            throw ModelStoreException(
                ModelStoreException.Reason.Io,
                "No downloaded file to commit for ${manifest.id}",
            )
        }

        // The target is replaced rather than merged into. A stale file from an
        // older version of the model must not survive.
        if (target.exists() && !target.delete()) {
            throw ModelStoreException(
                ModelStoreException.Reason.Io,
                "Could not replace the existing ${manifest.filename}",
            )
        }

        if (!partial.renameTo(target)) {
            // Renaming across filesystems fails. The partial file is in the
            // same directory, so this should not happen, but copying is the
            // safe fallback rather than losing the download.
            try {
                partial.copyTo(target, overwrite = true)
                partial.delete()
            } catch (e: IOException) {
                throw ModelStoreException(
                    ModelStoreException.Reason.Io,
                    "Could not move ${manifest.filename} into place: ${e.message}",
                    e,
                )
            }
        }
    }

    override suspend fun deletePartial(manifest: ModelManifest) {
        File(partialPathFor(manifest)).delete()
    }

    override suspend fun deleteCompleted(manifest: ModelManifest): Boolean =
        File(pathFor(manifest)).delete()

    override suspend fun hashPartial(manifest: ModelManifest): String? =
        hash(File(partialPathFor(manifest)))

    override suspend fun listFiles(): List<StoredFile> {
        ensureDirectory()
        val entries = modelsDirectory.listFiles() ?: return emptyList()

        val files = mutableListOf<StoredFile>()
        entries.forEach { file ->
            if (file.isDirectory) return@forEach

            val name = file.name
            // A partial file is not a model; it is an interrupted download.
            if (name.endsWith(PARTIAL_SUFFIX)) return@forEach

            val manifest = manifestFor(name) ?: return@forEach
            files.add(
                StoredFile(
                    manifest = manifest,
                    path = file.absolutePath,
                    sizeBytes = file.length(),
                    lastUsedEpochMillis = 0L,
                    inProgress = false,
                )
            )
        }
        return files
    }

    override fun availableSpace(): Long = availableSpaceBytes()

    /**
     * Finds the manifest a stored file belongs to.
     *
     * The file system only knows the file's name; the catalog maps names back
     * to manifests. A file that is not in the catalog is not managed by the
     * store, so it is left alone.
     */
    private fun manifestFor(filename: String): ModelManifest? =
        WhisperModels.ALL.firstOrNull { it.filename == filename }

    /**
     * Hashes a file in chunks.
     *
     * Model files are hundreds of megabytes. Reading one whole would exhaust
     * the heap on a mid-range phone, so the file is read in fixed-size blocks
     * and the digest is updated as it goes.
     */
    private fun hash(file: File): String? {
        if (!file.exists()) return null

        val digest = MessageDigest.getInstance("SHA-256")
        return try {
            RandomAccessFile(file, "r").use { raf ->
                val buffer = ByteArray(HASH_BUFFER_SIZE)
                while (true) {
                    val read = raf.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                }
            }
            digest.digest().toHexString()
        } catch (e: IOException) {
            throw ModelStoreException(
                ModelStoreException.Reason.Io,
                "Could not read ${file.name}: ${e.message}",
                e,
            )
        }
    }

    private fun ensureDirectory() {
        if (!modelsDirectory.exists()) modelsDirectory.mkdirs()
    }

    private fun ByteArray.toHexString(): String {
        val builder = StringBuilder(size * 2)
        for (byte in this) {
            val value = byte.toInt() and 0xFF
            builder.append(HEX_DIGITS[value ushr 4])
            builder.append(HEX_DIGITS[value and 0x0F])
        }
        return builder.toString()
    }

    private companion object {
        const val MODELS_DIRECTORY = "models"
        const val PARTIAL_SUFFIX = ".part"
        const val HASH_BUFFER_SIZE = 64 * 1024
        val HEX_DIGITS = "0123456789abcdef".toCharArray()
    }
}
