package com.kmp.modelstore

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.UByteVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.convert
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.Foundation.NSFileManager
import platform.posix.SEEK_SET
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fread
import platform.posix.fseek
import platform.posix.ftell
import platform.posix.fwrite
import platform.posix.rename
import platform.posix.unlink

/**
 * A [ModelFileSystem] backed by the app's Documents directory.
 *
 * The POSIX file API is used rather than `NSFileHandle`: it has no
 * interop surprises across Kotlin/Native versions, and it makes the
 * streaming read that hashing needs straightforward.
 *
 * iOS has no `StatFs` equivalent that the app can rely on for free space, so
 * the available space is reported as a large constant. The store treats it as
 * a hint rather than a guarantee.
 */
@OptIn(ExperimentalForeignApi::class)
class IosModelFileSystem(
    private val documentsDirectory: String,
    private val availableSpaceBytes: () -> Long = { Long.MAX_VALUE },
) : ModelFileSystem {

    private val modelsDirectory = "$documentsDirectory/$MODELS_DIRECTORY"

    override val rootDirectory: String
        get() = modelsDirectory

    override fun pathFor(manifest: ModelManifest): String =
        "$modelsDirectory/${manifest.filename}"

    override fun partialPathFor(manifest: ModelManifest): String =
        "$modelsDirectory/${manifest.filename}$PARTIAL_SUFFIX"

    override fun partialSize(manifest: ModelManifest): Long =
        fileSize(partialPathFor(manifest))

    override fun completedSize(manifest: ModelManifest): Long =
        fileSize(pathFor(manifest))

    override suspend fun appendToPartial(manifest: ModelManifest, bytes: ByteArray): Long {
        ensureDirectory()

        val path = partialPathFor(manifest)
        val file = fopen(path, "ab")
            ?: throw ModelStoreException(
                ModelStoreException.Reason.Io,
                "Could not open $path for writing",
            )

        try {
            bytes.usePinned { pinned ->
                val written = fwrite(pinned.addressOf(0), 1uL, bytes.size.toULong(), file)
                if (written.toInt() != bytes.size) {
                    throw ModelStoreException(
                        ModelStoreException.Reason.Io,
                        "Wrote $written of ${bytes.size} bytes to $path",
                    )
                }
            }
        } finally {
            fclose(file)
        }

        return fileSize(path)
    }

    override suspend fun commitPartial(manifest: ModelManifest) {
        val partial = partialPathFor(manifest)
        val target = pathFor(manifest)

        if (fileSize(partial) <= 0L) {
            throw ModelStoreException(
                ModelStoreException.Reason.Io,
                "No downloaded file to commit for ${manifest.id}",
            )
        }

        // The target is replaced rather than merged into. A stale file from an
        // older version of the model must not survive.
        unlink(target)

        if (rename(partial, target) != 0) {
            throw ModelStoreException(
                ModelStoreException.Reason.Io,
                "Could not move ${manifest.filename} into place",
            )
        }
    }

    override suspend fun deletePartial(manifest: ModelManifest) {
        unlink(partialPathFor(manifest))
    }

    override suspend fun deleteCompleted(manifest: ModelManifest): Boolean =
        unlink(pathFor(manifest)) == 0

    override suspend fun hashPartial(manifest: ModelManifest): String? =
        hash(partialPathFor(manifest))

    override suspend fun listFiles(): List<StoredFile> {
        ensureDirectory()

        val names = NSFileManager.defaultManager.contentsOfDirectoryAtPath(
            modelsDirectory,
            error = null,
        ) as? List<String> ?: return emptyList()

        return names.mapNotNull { name ->
            if (name.endsWith(PARTIAL_SUFFIX)) return@mapNotNull null
            val manifest = WhisperModels.ALL.firstOrNull { it.filename == name } ?: return@mapNotNull null
            StoredFile(
                manifest = manifest,
                path = pathFor(manifest),
                sizeBytes = fileSize(pathFor(manifest)),
                lastUsedEpochMillis = 0L,
                inProgress = false,
            )
        }
    }

    override fun availableSpace(): Long = availableSpaceBytes()

    private fun fileSize(path: String): Long {
        val file = fopen(path, "rb") ?: return 0L
        return try {
            fseek(file, 0, SEEK_SET)
            val size = ftell(file)
            if (size < 0) 0L else size
        } finally {
            fclose(file)
        }
    }

    private fun ensureDirectory() {
        val fileManager = NSFileManager.defaultManager
        if (!fileManager.fileExistsAtPath(modelsDirectory)) {
            fileManager.createDirectoryAtPath(
                modelsDirectory,
                withIntermediateDirectories = true,
                attributes = null,
                error = null,
            )
        }
    }

    /**
     * Hashes a file with SHA-256, reading it in blocks.
     *
     * The file is read in fixed-size blocks rather than whole, because model
     * files are hundreds of megabytes and the memory limit on iOS is low
     * enough that loading one would risk a termination.
     */
    @OptIn(ExperimentalForeignApi::class)
    private fun hash(path: String): String? {
        val file = fopen(path, "rb") ?: return null
        try {
            memScoped {
                val digest = allocArray<UByteVar>(CC_SHA256_DIGEST_LENGTH.toInt())
                val buffer = ByteArray(HASH_BUFFER_SIZE)

                while (true) {
                    val read = buffer.usePinned { pinned ->
                        fread(pinned.addressOf(0), 1uL, HASH_BUFFER_SIZE.toULong(), file)
                    }
                    if (read <= 0uL) break

                    buffer.usePinned { pinned ->
                        val length: UInt = read.toUInt()
                        CC_SHA256(pinned.addressOf(0).reinterpret<UByteVar>(), length, digest)
                    }
                }

                val builder = StringBuilder(CC_SHA256_DIGEST_LENGTH.toInt() * 2)
                for (i in 0 until CC_SHA256_DIGEST_LENGTH.toInt()) {
                    val byteValue = digest[i].toInt() and 0xFF
                    builder.append(HEX_DIGITS[byteValue ushr 4])
                    builder.append(HEX_DIGITS[byteValue and 0x0F])
                }
                return builder.toString()
            }
        } finally {
            fclose(file)
        }
    }

    private companion object {
        const val MODELS_DIRECTORY = "models"
        const val PARTIAL_SUFFIX = ".part"
        const val HASH_BUFFER_SIZE = 64 * 1024
        val HEX_DIGITS = "0123456789abcdef".toCharArray()
    }
}
