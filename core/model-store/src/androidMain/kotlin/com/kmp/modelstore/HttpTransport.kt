package com.kmp.modelstore

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * A [Transport] built on `HttpURLConnection`.
 *
 * `HttpURLConnection` is used rather than a third-party HTTP client: the
 * store needs a ranged GET, which is a few lines, and a client library would
 * add a dependency to every app that uses the store.
 *
 * The response is streamed. Model files are hundreds of megabytes, and
 * reading one into a byte array would exhaust the heap on a mid-range
 * phone.
 */
class HttpTransport(
    private val connectTimeoutMillis: Int = 15_000,
    private val readTimeoutMillis: Int = 30_000,
    private val bufferSize: Int = 64 * 1024,
) : Transport {

    override suspend fun fetchRange(
        url: String,
        range: ByteRange,
        onChunk: suspend (bytes: ByteArray, length: Int) -> Unit,
        onStatus: suspend (status: Int) -> Unit,
    ): TransportResponse {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = connectTimeoutMillis
                readTimeout = readTimeoutMillis
                requestMethod = "GET"
                // Hugging Face redirects to a CDN. The redirect is followed
                // automatically, and the range header survives it.
                setRequestProperty("Range", "bytes=${range.offset}-${range.offset + range.length - 1}")
                setRequestProperty("Accept-Encoding", "identity")
            }

            val status = connection.responseCode
            val contentLength = connection.contentLengthLong

            onStatus(status)

            if (status !in 200..299) {
                return TransportResponse(status = status, totalSize = -1L, contentLength = 0L)
            }

            // For a 206 the `Content-Length` is the length of the range, not
            // of the whole file, so it is not the total size. The total is
            // taken from `Content-Range` when the server sends it.
            val total = connection.getHeaderField("Content-Range")
                ?.substringAfter('/')
                ?.trim()
                ?.toLongOrNull()
                ?: if (status == 200) contentLength else -1L

            val buffer = ByteArray(bufferSize)
            var delivered = 0L

            connection.inputStream.use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break

                    delivered += read
                    onChunk(buffer, read)
                }
            }

            return TransportResponse(
                status = status,
                totalSize = total,
                contentLength = delivered,
            )
        } catch (e: IOException) {
            throw ModelStoreException(
                ModelStoreException.Reason.Network,
                "Could not reach ${url}: ${e.message}",
                e,
            )
        } finally {
            connection?.disconnect()
        }
    }
}
