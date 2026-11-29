package com.kmp.modelstore

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ModelManifestTest {

    private val validSha = "a".repeat(64)

    private fun manifest(
        id: String = "model",
        version: String = "1",
        sha256: String = validSha,
        sizeBytes: Long = 1024,
        filename: String = "model.bin",
    ) = ModelManifest(
        id = id,
        version = version,
        url = "https://example.com/model.bin",
        sha256 = sha256,
        sizeBytes = sizeBytes,
        filename = filename,
    )

    @Test
    fun `a manifest with valid fields is accepted`() {
        val manifest = manifest()
        assertEquals("model", manifest.id)
        assertEquals(1024L, manifest.sizeBytes)
    }

    @Test
    fun `the cache key includes the version`() {
        assertNotEquals(
            manifest(version = "1").cacheKey,
            manifest(version = "2").cacheKey,
        )
    }

    @Test
    fun `a blank id is rejected`() {
        assertFailsWith<IllegalArgumentException> { manifest(id = "  ") }
    }

    @Test
    fun `a blank version is rejected`() {
        assertFailsWith<IllegalArgumentException> { manifest(version = "") }
    }

    @Test
    fun `a non-positive size is rejected`() {
        assertFailsWith<IllegalArgumentException> { manifest(sizeBytes = 0) }
        assertFailsWith<IllegalArgumentException> { manifest(sizeBytes = -1) }
    }

    @Test
    fun `a checksum that is not 64 hex characters is rejected`() {
        assertFailsWith<IllegalArgumentException> { manifest(sha256 = "abc") }
        assertFailsWith<IllegalArgumentException> { manifest(sha256 = "z".repeat(64)) }
        // Uppercase is not the form the catalog uses.
        assertFailsWith<IllegalArgumentException> { manifest(sha256 = "A".repeat(64)) }
    }
}

class WhisperModelsTest {

    @Test
    fun `the catalog offers tiny, base and small`() {
        assertEquals(3, WhisperModels.ALL.size)
        assertTrue(WhisperModels.ALL.any { it == WhisperModels.TINY })
        assertTrue(WhisperModels.ALL.any { it == WhisperModels.BASE })
        assertTrue(WhisperModels.ALL.any { it == WhisperModels.SMALL })
    }

    @Test
    fun `the catalog is ordered smallest first`() {
        val sizes = WhisperModels.ALL.map { it.sizeBytes }
        assertEquals(sizes.sorted(), sizes)
    }

    @Test
    fun `every model is reachable without a token`() {
        WhisperModels.ALL.forEach { model ->
            assertTrue(
                model.url.startsWith("https://huggingface.co/"),
                "${model.id} should be served from Hugging Face",
            )
            // No query parameter that would carry a token.
            assertTrue(
                !model.url.contains("token="),
                "${model.id} should not need a token",
            )
        }
    }

    @Test
    fun `every model has a distinct id, filename and checksum`() {
        assertEquals(WhisperModels.ALL.size, WhisperModels.ALL.map { it.id }.toSet().size)
        assertEquals(WhisperModels.ALL.size, WhisperModels.ALL.map { it.filename }.toSet().size)
        assertEquals(WhisperModels.ALL.size, WhisperModels.ALL.map { it.sha256 }.toSet().size)
    }

    @Test
    fun `the default is one of the models in the catalog`() {
        assertTrue(WhisperModels.ALL.contains(WhisperModels.DEFAULT))
    }
}
