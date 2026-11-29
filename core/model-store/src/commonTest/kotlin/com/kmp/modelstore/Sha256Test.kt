package com.kmp.modelstore

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Checks the test SHA-256 against the published test vectors.
 *
 * The store's tests compare a downloaded file's digest with a manifest
 * checksum, and the manifest checksum is computed with this helper. If the
 * helper were wrong, every checksum test would pass for the wrong reason.
 */
class Sha256Test {

    @Test
    fun `an empty input hashes to the empty digest`() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            sha256(ByteArray(0)),
        )
    }

    @Test
    fun `the abc vector hashes correctly`() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            sha256("abc".encodeToByteArray()),
        )
    }

    @Test
    fun `the two block vector hashes correctly`() {
        assertEquals(
            "248d6a61d20638b8e5c026930c3e6039a33ce45964ff2167f6ecedd419db06c1",
            sha256(
                "abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq".encodeToByteArray()
            ),
        )
    }

    @Test
    fun `a million a vector hashes correctly`() {
        val bytes = ByteArray(1_000_000) { 'a'.code.toByte() }
        assertEquals(
            "cdc76e5c9914fb9281a1c7e284d73e67f1809a48a497200e046d39ccc7112cd0",
            sha256(bytes),
        )
    }
}
