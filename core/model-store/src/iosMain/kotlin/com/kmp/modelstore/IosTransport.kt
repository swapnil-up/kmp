package com.kmp.modelstore

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.trySendBlocking
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSURL
import platform.Foundation.NSURLResponse
import platform.Foundation.NSURLSession
import platform.Foundation.NSURLSessionConfiguration
import platform.Foundation.NSURLSessionDataDelegateProtocol
import platform.Foundation.NSURLSessionDataTask
import platform.Foundation.NSURLSessionResponseAllow
import platform.Foundation.NSURLSessionResponseDisposition
import platform.Foundation.NSURLSessionTask
import platform.Foundation.setValue
import platform.darwin.NSObject
import platform.posix.memcpy
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * A [Transport] built on `NSURLSession`.
 *
 * `NSURLSession` is used rather than a third-party HTTP client: the store
 * needs a ranged GET, which `NSMutableURLRequest` provides with a header, and
 * a client library would add a dependency to every app that uses the store.
 *
 * The session's delegate receives the response in pieces, so the body is
 * never held in memory all at once. Model files are hundreds of megabytes,
 * and the memory limit on iOS is low enough that buffering one would risk a
 * termination.
 */
class IosTransport(
    private val session: NSURLSession = NSURLSession.sessionWithConfiguration(
        NSURLSessionConfiguration.defaultSessionConfiguration,
    ),
) : Transport {

    override suspend fun fetchRange(
        url: String,
        range: ByteRange,
        onChunk: suspend (bytes: ByteArray, length: Int) -> Unit,
        onStatus: suspend (status: Int) -> Unit,
    ): TransportResponse {
        val request = NSMutableURLRequest.requestWithURL(
            NSURL.URLWithString(url) ?: throw ModelStoreException(
                ModelStoreException.Reason.Network,
                "Not a usable URL: $url",
            )
        )

        // Hugging Face redirects to a CDN. URLSession follows the redirect
        // and the range header survives it.
        request.setValue(
            "bytes=${range.offset}-${range.offset + range.length - 1}",
            forHTTPHeaderField = "Range",
        )
        // Without this the server may compress the response, and the byte
        // offsets in a range request would no longer line up with the file.
        request.setValue("identity", forHTTPHeaderField = "Accept-Encoding")

        val collector = ResponseCollector()

        return try {
            collector.await(session, request, onChunk, onStatus)
        } catch (e: ModelStoreException) {
            throw e
        } catch (e: Exception) {
            throw ModelStoreException(
                ModelStoreException.Reason.Network,
                "Could not reach $url: ${e.message}",
                e,
            )
        }
    }
}

/**
 * Collects the response of a single request.
 *
 * `NSURLSession` delivers the response through its delegate rather than
 * through a callback, so a delegate object is needed to gather the bytes.
 * One collector serves one request.
 *
 * The delegate callback is not a coroutine, so the chunks are handed over
 * through a channel.
 *
 * The channel is **bounded**. An unbounded one would let the delegate queue
 * the whole response in memory if the consumer fell behind — and the
 * consumer writes to disk, which is slower than the network. That is how a
 * 487 MB model ends up in the heap. A bounded channel applies backpressure
 * instead: the delegate waits for the chunk to be taken, and the network
 * waits with it.
 *
 * The chunk size is one buffer's worth, so the memory held at any moment is
 * the channel's capacity plus the chunk being copied.
 */
@OptIn(ExperimentalForeignApi::class)
private class ResponseCollector : NSObject(), NSURLSessionDataDelegateProtocol {

    private var status: Int = 0
    private var totalSize: Long = -1L
    private var delivered: Long = 0L

    // The status arrives before the body, so it is the first thing sent
    // through the channel.
    private sealed interface Event {
        class Status(val value: Int) : Event
        class Chunk(val bytes: ByteArray) : Event
    }

    private val events = Channel<Event>(capacity = CHANNEL_CAPACITY)

    /**
     * Starts the request and waits for it to finish.
     */
    suspend fun await(
        session: NSURLSession,
        request: NSMutableURLRequest,
        onChunk: suspend (ByteArray, Int) -> Unit,
        onStatus: suspend (Int) -> Unit,
    ): TransportResponse =
        suspendCancellableCoroutine { continuation ->
            val task = session.dataTaskWithRequest(request)
            continuation.invokeOnCancellation { task.cancel() }

            // The chunks and the completion are handled in a separate
            // coroutine, because the delegate callback cannot suspend. The
            // scope is tied to the continuation, so it is cancelled with it.
            val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
            continuation.invokeOnCancellation { scope.cancel() }

            scope.launch {
                try {
                    for (event in events) {
                        when (event) {
                            is Event.Status -> onStatus(event.value)
                            is Event.Chunk -> onChunk(event.bytes, event.bytes.size)
                        }
                    }

                    val error = completionError
                    if (error != null) {
                        continuation.resumeWithException(
                            ModelStoreException(
                                ModelStoreException.Reason.Network,
                                "Could not reach the server: ${error.localizedDescription}",
                            )
                        )
                    } else {
                        continuation.resume(
                            TransportResponse(
                                status = status,
                                totalSize = totalSize,
                                contentLength = delivered,
                            )
                        )
                    }
                } catch (e: Exception) {
                    continuation.resumeWithException(
                        ModelStoreException(
                            ModelStoreException.Reason.Network,
                            "The download failed: ${e.message}",
                            e,
                        )
                    )
                }
            }

            task.resume()
        }

    private var completionError: NSError? = null

    override fun URLSession(
        session: NSURLSession,
        dataTask: NSURLSessionDataTask,
        didReceiveData: NSData,
    ) {
        val chunk = didReceiveData.toByteArray()
        if (chunk.isEmpty()) return

        delivered += chunk.size

        // The delegate runs on the session's operation queue. The send
        // blocks when the channel is full, which is what holds the memory
        // down: the network waits for the disk to catch up rather than
        // racing ahead. A dropped chunk would corrupt the file, so the
        // result is checked.
        val result = events.trySendBlocking(Event.Chunk(chunk))
        if (result.isFailure) {
            // The request was cancelled or failed. The task is stopped so
            // the session does not keep calling the delegate.
            dataTask.cancel()
        }
    }

    override fun URLSession(
        session: NSURLSession,
        dataTask: NSURLSessionDataTask,
        didReceiveResponse: NSURLResponse,
        completionHandler: (NSURLSessionResponseDisposition) -> Unit,
    ) {
        val http = didReceiveResponse as? NSHTTPURLResponse
        status = http?.statusCode?.toInt() ?: 0

        totalSize = http?.allHeaderFields
            ?.get("Content-Range")
            ?.toString()
            ?.substringAfter('/')
            ?.trim()
            ?.toLongOrNull()
            ?: -1L

        events.trySendBlocking(Event.Status(status))
        completionHandler(NSURLSessionResponseAllow)
    }

    override fun URLSession(
        session: NSURLSession,
        task: NSURLSessionTask,
        didCompleteWithError: NSError?,
    ) {
        completionError = didCompleteWithError
        // Closing the channel ends the loop that reads the events.
        events.close()
    }
}

/**
 * How many chunks may be queued before the delegate has to wait.
 *
 * Each chunk is one network buffer, so this bounds the memory the transport
 * holds to a few buffers rather than the whole file.
 */
private const val CHANNEL_CAPACITY = 4

/**
 * Copies an `NSData` into a Kotlin byte array.
 */
@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val length = this.length.toInt()
    if (length == 0) return ByteArray(0)

    val result = ByteArray(length)
    result.usePinned { pinned ->
        memcpy(pinned.addressOf(0), this.bytes, this.length)
    }
    return result
}
