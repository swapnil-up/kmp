package com.kmp.modelstore

import kotlinx.coroutines.runBlocking
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Checks the catalog against the real Hugging Face server.
 *
 * This test is skipped unless it is asked for, because it downloads the
 * whole catalog — around 700 MB — and takes a couple of minutes. It is here
 * so the catalog can be checked when a model's checksum is questioned, and
 * it is what keeps the published sizes and checksums honest.
 *
 * Run it with:
 *
 * ```
 * ./gradlew :core:model-store:testAndroidHostTest \
 *   --tests '*CatalogLiveTest*' -DmodelStore.live=true
 * ```
 *
 * It uses `runBlocking` rather than `runTest` because the test's virtual
 * clock does not advance while the network call is in flight, so `runTest`
 * would time it out.
 *
 * It also hashes the file as it streams rather than collecting it, for the
 * same reason the store does: a 487 MB model does not fit in a test's heap.
 */
class CatalogLiveTest {

    @Test
    fun `every model in the catalog is reachable and matches its checksum`() {
        if (!isEnabled()) {
            println("Skipping the live catalog test. Set -DmodelStore.live=true to run it.")
            return
        }

        runBlocking {
            val transport = HttpTransport()

            WhisperModels.ALL.forEach { model ->
                val digest = MessageDigest.getInstance("SHA-256")
                var received = 0L

                val response = transport.fetchRange(
                    url = model.url,
                    range = ByteRange(offset = 0, length = model.sizeBytes),
                    onChunk = { bytes, length ->
                        digest.update(bytes, 0, length)
                        received += length
                    },
                )

                assertEquals(
                    206,
                    response.status,
                    "${model.id} should support range requests",
                )

                assertEquals(
                    model.sizeBytes,
                    response.totalSize,
                    "${model.id} is not the size the catalog says",
                )

                assertEquals(
                    model.sizeBytes,
                    received,
                    "${model.id} did not send the whole file",
                )

                assertEquals(
                    model.sha256,
                    digest.digest().joinToString("") { "%02x".format(it) },
                    "${model.id} does not match the checksum in the catalog",
                )
            }
        }
    }

    private fun isEnabled(): Boolean =
        System.getProperty("modelStore.live")?.toBoolean() == true
}
