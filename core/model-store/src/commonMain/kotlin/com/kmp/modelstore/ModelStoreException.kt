package com.kmp.modelstore

/**
 * A failure in the model store.
 *
 * The [reason] says what went wrong without forcing a caller to parse an
 * exception message, so the UI can react differently to "the download failed"
 * and "the file was corrupted".
 */
class ModelStoreException(
    val reason: Reason,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {

    /** What kind of failure occurred. */
    enum class Reason {
        /** The network request failed or the server returned an error. */
        Network,

        /** The downloaded file's SHA-256 does not match the manifest. */
        ChecksumMismatch,

        /** The downloaded file's size does not match the manifest. */
        SizeMismatch,

        /** There is not enough free space for the download. */
        InsufficientSpace,

        /** The file could not be read or written. */
        Io,
    }
}
