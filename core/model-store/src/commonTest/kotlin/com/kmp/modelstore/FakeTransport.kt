package com.kmp.modelstore

/**
 * A [Transport] that serves a fixed file from memory.
 *
 * The fake can be told to behave in the ways a real server does that the
 * store has to cope with: it can ignore range requests and send the whole
 * file, and it can fail partway through.
 *
 * The bytes are handed over in blocks, the same way a real transport does,
 * so the store's streaming path is exercised rather than a shortcut.
 */
class FakeTransport(
    private val content: ByteArray,
    private val totalSize: Long = content.size.toLong(),
    /** When true, the fake ignores the range and returns the whole file. */
    private val supportsRanges: Boolean = true,
    /** How many bytes each block holds. */
    private val blockSize: Int = 1024,
) : Transport {

    /** The ranges that were requested, in order. */
    val requestedRanges = mutableListOf<ByteRange>()

    /**
     * When set, the fake throws this instead of answering.
     */
    var failure: Exception? = null

    /**
     * How many bytes to serve before the connection drops.
     *
     * The bytes before the drop are delivered and the rest are lost, which is
     * what a connection that dies mid-stream looks like: the caller has
     * written part of the file and the rest never arrives.
     */
    var failAfterBytes: Int? = null

    override suspend fun fetchRange(
        url: String,
        range: ByteRange,
        onChunk: suspend (bytes: ByteArray, length: Int) -> Unit,
        onStatus: suspend (status: Int) -> Unit,
    ): TransportResponse {
        requestedRanges += range

        failure?.let { throw it }

        if (!supportsRanges) {
            onStatus(200)
            deliver(content, onChunk)
            return TransportResponse(status = 200, totalSize = totalSize, contentLength = content.size.toLong())
        }

        val start = range.offset.coerceIn(0L, totalSize).toInt()
        val end = (range.offset + range.length).coerceIn(0L, totalSize).toInt()
        val slice = content.copyOfRange(start, end)

        val failAfter = failAfterBytes
        if (failAfter != null) {
            // The connection drops partway through this response. The bytes
            // before the drop are delivered, so the caller writes them and
            // keeps them; the rest never arrive.
            val delivered = slice.copyOfRange(0, minOf(failAfter, slice.size))
            onStatus(206)
            deliver(delivered, onChunk)
            throw PartialDeliveryException(delivered.size.toLong())
        }

        onStatus(206)
        deliver(slice, onChunk)

        return TransportResponse(
            status = 206,
            totalSize = totalSize,
            contentLength = slice.size.toLong(),
        )
    }

    /**
     * Hands the bytes over in blocks, the way a real transport does.
     */
    private suspend fun deliver(
        bytes: ByteArray,
        onChunk: suspend (bytes: ByteArray, length: Int) -> Unit,
    ) {
        var offset = 0
        while (offset < bytes.size) {
            val take = minOf(blockSize, bytes.size - offset)
            onChunk(bytes.copyOfRange(offset, offset + take), take)
            offset += take
        }
    }
}
