package com.kmp.modelstore

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ModelStoreTest {

    private val content = ByteArray(4096) { (it % 251).toByte() }
    private val checksum = sha256(content)

    private fun manifest(
        id: String = "test-model",
        version: String = "1",
        sizeBytes: Long = content.size.toLong(),
        sha256: String = checksum,
    ) = ModelManifest(
        id = id,
        version = version,
        url = "https://example.com/$id.bin",
        sha256 = sha256,
        sizeBytes = sizeBytes,
        filename = "$id.bin",
    )

    private fun store(
        transport: Transport,
        fileSystem: FakeModelFileSystem = FakeModelFileSystem(),
        registry: ModelRegistry = FakeModelRegistry(),
        now: Long = 1_000L,
    ) = DefaultModelStore(
        fileSystem = fileSystem,
        transport = transport,
        registry = registry,
        now = { now },
    )

    // -----------------------------------------------------------------------
    // Downloading
    // -----------------------------------------------------------------------

    @Test
    fun `downloads a model and verifies its checksum`() = runTest {
        val model = manifest()
        val fileSystem = FakeModelFileSystem()
        val transport = FakeTransport(content)
        val store = store(transport, fileSystem)

        val result = store.ensureModel(model)

        assertEquals(model.cacheKey, result.manifest.cacheKey)
        assertEquals(content.size.toLong(), result.bytes)
        assertFalse(result.resumed)
        assertContentEquals(content, fileSystem.completedBytes(model))
    }

    @Test
    fun `reports progress while downloading`() = runTest {
        val model = manifest()
        val transport = FakeTransport(content)
        val store = store(transport)

        val updates = store.downloadModel(model).toList()

        assertTrue(updates.isNotEmpty())
        assertEquals(content.size.toLong(), updates.last().bytesDownloaded)
        assertEquals(1f, updates.last().fraction)
        // Progress only ever moves forward.
        updates.zipWithNext { a, b ->
            assertTrue(b.bytesDownloaded >= a.bytesDownloaded)
        }
    }

    @Test
    fun `a cached model is returned without another download`() = runTest {
        val model = manifest()
        val transport = FakeTransport(content)
        val store = store(transport)

        store.ensureModel(model)
        val requestsAfterFirst = transport.requestedRanges.size

        val second = store.ensureModel(model)

        assertEquals(requestsAfterFirst, transport.requestedRanges.size)
        assertEquals(content.size.toLong(), second.bytes)
        assertFalse(second.resumed)
    }

    @Test
    fun `the cached model is found after downloading`() = runTest {
        val model = manifest()
        val store = store(FakeTransport(content))

        assertNull(store.getCachedModel(model))

        store.ensureModel(model)

        val cached = assertNotNull(store.getCachedModel(model))
        assertEquals(content.size.toLong(), cached.sizeBytes)
    }

    // -----------------------------------------------------------------------
    // Verification
    // -----------------------------------------------------------------------

    @Test
    fun `a checksum mismatch fails the download and discards the file`() = runTest {
        val model = manifest(sha256 = "0".repeat(64))
        val fileSystem = FakeModelFileSystem()
        val store = store(FakeTransport(content), fileSystem)

        val failure = assertFailsWith<ModelStoreException> {
            store.ensureModel(model)
        }

        assertEquals(ModelStoreException.Reason.ChecksumMismatch, failure.reason)
        // The corrupt file is not left behind. A file that looks complete but
        // is wrong is worse than no file at all.
        assertNull(fileSystem.completedBytes(model))
        assertNull(fileSystem.partialBytes(model))
        assertNull(store.getCachedModel(model))
    }

    @Test
    fun `a size mismatch fails the download`() = runTest {
        val model = manifest(sizeBytes = content.size.toLong() + 10)
        val store = store(FakeTransport(content))

        val failure = assertFailsWith<ModelStoreException> {
            store.ensureModel(model)
        }

        assertEquals(ModelStoreException.Reason.SizeMismatch, failure.reason)
    }

    @Test
    fun `a network failure is reported as a network error`() = runTest {
        val model = manifest()
        val transport = FakeTransport(content)
        transport.failure = ModelStoreException(
            ModelStoreException.Reason.Network,
            "no route to host",
        )
        val store = store(transport)

        val failure = assertFailsWith<ModelStoreException> {
            store.ensureModel(model)
        }

        assertEquals(ModelStoreException.Reason.Network, failure.reason)
    }

    // -----------------------------------------------------------------------
    // Resuming
    // -----------------------------------------------------------------------

    @Test
    fun `an interrupted download resumes from the partial file`() = runTest {
        val model = manifest()
        val fileSystem = FakeModelFileSystem()
        val transport = FakeTransport(content)
        val store = store(transport, fileSystem)

        // The first attempt is interrupted after half the file.
        transport.failAfterBytes = content.size / 2
        assertFailsWith<ModelStoreException> { store.ensureModel(model) }

        val partialSize = fileSystem.partialSize(model)
        assertTrue(partialSize > 0, "the partial file should have survived")

        // The second attempt resumes.
        transport.failAfterBytes = null
        val result = store.ensureModel(model)

        assertTrue(result.resumed, "the download should have resumed")
        assertContentEquals(content, fileSystem.completedBytes(model))
        // The resumed request asked for the rest of the file, not all of it.
        val lastRange = transport.requestedRanges.last()
        assertEquals(partialSize, lastRange.offset)
    }

    @Test
    fun `a server that ignores the range request restarts the download`() = runTest {
        val model = manifest()
        val fileSystem = FakeModelFileSystem()
        val transport = FakeTransport(content, supportsRanges = false)
        val store = store(transport, fileSystem)

        val result = store.ensureModel(model)

        assertFalse(result.resumed)
        assertContentEquals(content, fileSystem.completedBytes(model))
    }

    @Test
    fun `a partial file larger than the model is discarded`() = runTest {
        val model = manifest()
        val fileSystem = FakeModelFileSystem()
        val store = store(FakeTransport(content), fileSystem)

        // A partial file that cannot be a prefix of the model.
        fileSystem.seedPartial(model, ByteArray(content.size + 100))

        val result = store.ensureModel(model)

        assertFalse(result.resumed)
        assertContentEquals(content, fileSystem.completedBytes(model))
    }

    // -----------------------------------------------------------------------
    // Deleting
    // -----------------------------------------------------------------------

    @Test
    fun `deleting a model removes it`() = runTest {
        val model = manifest()
        val fileSystem = FakeModelFileSystem()
        val registry = FakeModelRegistry()
        val store = store(FakeTransport(content), fileSystem, registry)

        store.ensureModel(model)
        assertTrue(store.deleteModel(model))

        assertNull(store.getCachedModel(model))
        assertNull(fileSystem.completedBytes(model))
        assertNull(registry.lastUsed(model))
    }

    @Test
    fun `deleting a model that is not there reports nothing removed`() = runTest {
        val model = manifest()
        val store = store(FakeTransport(content))

        assertFalse(store.deleteModel(model))
    }

    @Test
    fun `deleting everything removes every model`() = runTest {
        val first = manifest(id = "first")
        val second = manifest(id = "second")
        val fileSystem = FakeModelFileSystem()
        val store = store(FakeTransport(content), fileSystem)

        store.ensureModel(first)
        store.ensureModel(second)

        assertEquals(2, store.deleteAll())
        assertEquals(0L, store.usedSpace())
    }

    // -----------------------------------------------------------------------
    // Eviction
    // -----------------------------------------------------------------------

    @Test
    fun `eviction keeps the store within its limit`() = runTest {
        val first = manifest(id = "first")
        val second = manifest(id = "second")
        val fileSystem = FakeModelFileSystem()
        val registry = FakeModelRegistry()
        val store = store(FakeTransport(content), fileSystem, registry)

        store.ensureModel(first)
        store.ensureModel(second)

        val limit = content.size.toLong()
        val reclaimed = store.evictIfNeeded(limit)

        assertTrue(reclaimed > 0, "something should have been evicted")
        assertTrue(store.usedSpace() <= limit, "the store should now fit")
    }

    @Test
    fun `eviction removes the least recently used model first`() = runTest {
        val old = manifest(id = "old")
        val recent = manifest(id = "recent")
        val fileSystem = FakeModelFileSystem()
        val registry = FakeModelRegistry()

        var clock = 100L
        val store = DefaultModelStore(
            fileSystem = fileSystem,
            transport = FakeTransport(content),
            registry = registry,
            now = { clock },
        )

        store.ensureModel(old)
        clock = 200L
        store.ensureModel(recent)

        // The old model is used again, so the recent one is now the least
        // recently used.
        clock = 300L
        store.getCachedModel(old)
        registry.touch(old, 300L)

        store.evictIfNeeded(content.size.toLong())

        // `recent` was used less recently than `old`, so it is the one that
        // goes.
        assertNull(fileSystem.completedBytes(recent), "the less recently used model should have been evicted")
        assertNotNull(fileSystem.completedBytes(old), "the more recently used model should have been kept")
    }

    @Test
    fun `eviction does nothing when the store is already within its limit`() = runTest {
        val model = manifest()
        val store = store(FakeTransport(content))

        store.ensureModel(model)

        assertEquals(0L, store.evictIfNeeded(Long.MAX_VALUE))
        assertNotNull(store.getCachedModel(model))
    }

    @Test
    fun `eviction never removes a download in progress`() = runTest {
        val model = manifest()
        val fileSystem = FakeModelFileSystem()
        val store = store(FakeTransport(content), fileSystem)

        // A partial file, as an interrupted download would leave behind.
        fileSystem.seedPartial(model, ByteArray(100))

        store.evictIfNeeded(0)

        assertNotNull(fileSystem.partialBytes(model), "the partial file should have survived")
    }

    // -----------------------------------------------------------------------
    // Space
    // -----------------------------------------------------------------------

    @Test
    fun `used space counts the cached models`() = runTest {
        val first = manifest(id = "first")
        val second = manifest(id = "second")
        val store = store(FakeTransport(content))

        store.ensureModel(first)
        store.ensureModel(second)

        assertEquals(content.size.toLong() * 2, store.usedSpace())
    }

    @Test
    fun `available space comes from the file system`() = runTest {
        val fileSystem = FakeModelFileSystem(available = 1234L)
        val store = store(FakeTransport(content), fileSystem)

        assertEquals(1234L, store.availableSpace)
    }
}
