package com.kmp.modelstore

/**
 * A byte range of a remote file.
 *
 * @property offset The first byte to read, counted from the start of the file.
 * @property length How many bytes to read.
 */
data class ByteRange(
    val offset: Long,
    val length: Long,
)

/**
 * What the server said about a ranged request.
 *
 * @property status The HTTP status code.
 * @property totalSize The size of the complete remote file, or -1 if the
 *   server did not say.
 * @property contentLength How many bytes this response carries.
 */
data class TransportResponse(
    val status: Int,
    val totalSize: Long,
    val contentLength: Long,
)

/**
 * A failure that carries the bytes that arrived before it.
 *
 * A connection that dies partway through a response delivers the bytes it
 * managed to send and then fails. Those bytes are worth keeping: writing
 * them to the partial file is what lets the next attempt resume instead of
 * starting over.
 *
 * A transport may throw this instead of a plain network failure to say
 * how much arrived. It is optional — the store keeps whatever was written
 * to the partial file either way, because the bytes are written as they
 * arrive rather than collected in memory first.
 */
class PartialDeliveryException(
    val delivered: Long,
    cause: Throwable? = null,
) : Exception("The connection dropped after $delivered bytes", cause)

/**
 * Reads bytes from a remote file.
 *
 * The store uses this to download model files. It is an interface rather than
 * a concrete HTTP client so that the download protocol — resuming, verifying
 * the checksum, reacting to a server that ignores ranges — can be tested
 * without a network.
 *
 * Implementations should follow redirects and should not follow them into an
 * authenticated endpoint: model URLs are meant to be readable by anyone.
 *
 * An implementation that fails partway through a response may throw
 * [PartialDeliveryException] with the number of bytes that arrived. The
 * store keeps whatever was written to the partial file either way, so this
 * is a hint rather than a requirement.
 *
 * **The body is streamed, not buffered.** Model files are hundreds of
 * megabytes; an implementation that returned the whole body as a byte array
 * would exhaust the heap on a mid-range phone. The bytes are handed to
 * [onChunk] as they arrive and are never all held at once.
 */
interface Transport {

    /**
     * Fetches [range] from [url], handing the bytes to [onChunk] as they
     * arrive.
     *
     * If the server does not support range requests it will send the whole
     * file with status 200; the caller is responsible for discarding bytes
     * before [range].offset. If the server supports ranges it returns status
     * 206 and exactly the requested bytes.
     *
     * @param onChunk called with each block of bytes. The array is the
     *   transport's own buffer and is overwritten by the next call, so a
     *   caller that keeps the bytes must copy them.
     * @param onStatus called once, with the response status, before the
     *   first block of bytes. The status tells the caller whether the
     *   server honoured the range request.
     * @return what the server said about the response.
     */
    suspend fun fetchRange(
        url: String,
        range: ByteRange,
        onChunk: suspend (bytes: ByteArray, length: Int) -> Unit,
        onStatus: suspend (status: Int) -> Unit = {},
    ): TransportResponse
}
