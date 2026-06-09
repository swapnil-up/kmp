package com.soundsentinel.core.audio

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WavRecoveryTest {

    @Test
    fun `create header with zero data`() {
        val header = WavRecovery.createHeader(0)
        assertEquals(WavRecovery.HEADER_SIZE, header.size)
        assertContentEquals(byteArrayOf('R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte()), header.copyOfRange(0, 4))
        assertContentEquals(byteArrayOf('W'.code.toByte(), 'A'.code.toByte(), 'V'.code.toByte(), 'E'.code.toByte()), header.copyOfRange(8, 12))
        assertContentEquals(byteArrayOf('d'.code.toByte(), 'a'.code.toByte(), 't'.code.toByte(), 'a'.code.toByte()), header.copyOfRange(36, 40))
    }

    @Test
    fun `create header with data matches riff size field`() {
        val header = WavRecovery.createHeader(1000)
        val fileSizeMinus8 = readInt32LE(header, 4)
        assertEquals(WavRecovery.HEADER_SIZE + 1000 - 8, fileSizeMinus8)
    }

    @Test
    fun `create header data chunk size matches`() {
        val header = WavRecovery.createHeader(4096)
        val dataSize = readInt32LE(header, 40)
        assertEquals(4096, dataSize)
    }

    @Test
    fun `create header with custom format`() {
        val header = WavRecovery.createHeader(0, sampleRate = 44100, bitsPerSample = 16, channels = 2)
        val sampleRate = readInt32LE(header, 24)
        val channels = readInt16LE(header, 22)
        val bitsPerSample = readInt16LE(header, 34)
        val byteRate = readInt32LE(header, 28)
        val blockAlign = readInt16LE(header, 32)
        assertEquals(44100, sampleRate)
        assertEquals(2, channels)
        assertEquals(16, bitsPerSample)
        assertEquals(44100 * 2 * 16 / 8, byteRate)
        assertEquals(2 * 16 / 8, blockAlign)
    }

    @Test
    fun `total file size calculation`() {
        assertEquals(WavRecovery.HEADER_SIZE, WavRecovery.totalFileSize(0))
        assertEquals(WavRecovery.HEADER_SIZE + 100, WavRecovery.totalFileSize(100))
    }

    @Test
    fun `data size from total file size`() {
        assertEquals(0, WavRecovery.dataSize(WavRecovery.HEADER_SIZE))
        assertEquals(100, WavRecovery.dataSize(WavRecovery.HEADER_SIZE + 100))
    }

    @Test
    fun `data size clamped to zero when below header`() {
        assertEquals(0, WavRecovery.dataSize(10))
    }

    @Test
    fun `recover intact wav returns full audio and not corrupted`() {
        val audio = ByteArray(256) { it.toByte() }
        val wav = WavRecovery.createHeader(audio.size) + audio
        val result = WavRecovery.recover(wav)
        assertContentEquals(audio, result.audioData)
        assertEquals(audio.size, result.expectedDataSize)
        assertEquals(audio.size, result.actualDataSize)
        assertFalse(result.isCorrupted)
    }

    @Test
    fun `recover truncated wav returns partial and marked corrupted`() {
        val audio = ByteArray(1000) { 0xAB.toByte() }
        val wav = WavRecovery.createHeader(audio.size) + audio
        val truncated = wav.copyOfRange(0, WavRecovery.HEADER_SIZE + 300)
        val result = WavRecovery.recover(truncated)
        assertContentEquals(audio.copyOfRange(0, 300), result.audioData)
        assertEquals(1000, result.expectedDataSize)
        assertEquals(300, result.actualDataSize)
        assertTrue(result.isCorrupted)
    }

    @Test
    fun `recover empty bytes returns empty not corrupted`() {
        val result = WavRecovery.recover(ByteArray(0))
        assertContentEquals(ByteArray(0), result.audioData)
        assertFalse(result.isCorrupted)
    }

    @Test
    fun `recover less than header size returns raw pcm corrupted`() {
        val raw = ByteArray(20) { 0x42.toByte() }
        val result = WavRecovery.recover(raw)
        assertContentEquals(raw, result.audioData)
        assertTrue(result.isCorrupted)
    }

    @Test
    fun `recover with corrupted riff marker returns raw pcm corrupted`() {
        val audio = ByteArray(100) { 0x77.toByte() }
        val wav = WavRecovery.createHeader(audio.size) + audio
        val corrupted = wav.copyOf()
        corrupted[0] = 0x00
        val result = WavRecovery.recover(corrupted)
        assertContentEquals(corrupted, result.audioData)
        assertTrue(result.isCorrupted)
    }

    @Test
    fun `recover with corrupted wave marker returns raw pcm corrupted`() {
        val audio = ByteArray(100) { 0x55.toByte() }
        val wav = WavRecovery.createHeader(audio.size) + audio
        val corrupted = wav.copyOf()
        corrupted[9] = 0x00
        val result = WavRecovery.recover(corrupted)
        assertContentEquals(corrupted, result.audioData)
        assertTrue(result.isCorrupted)
    }

    @Test
    fun `round trip create and recover`() {
        val audio = ByteArray(512) { (it % 256).toByte() }
        val wav = WavRecovery.createHeader(audio.size) + audio
        val result = WavRecovery.recover(wav)
        assertContentEquals(audio, result.audioData)
        assertFalse(result.isCorrupted)
    }

    @Test
    fun `recover with exact header size and no audio`() {
        val wav = WavRecovery.createHeader(0)
        val result = WavRecovery.recover(wav)
        assertContentEquals(ByteArray(0), result.audioData)
        assertEquals(0, result.expectedDataSize)
        assertEquals(0, result.actualDataSize)
        assertFalse(result.isCorrupted)
    }

    companion object {
        fun readInt32LE(buffer: ByteArray, offset: Int): Int {
            return (buffer[offset].toInt() and 0xFF) or
                ((buffer[offset + 1].toInt() and 0xFF) shl 8) or
                ((buffer[offset + 2].toInt() and 0xFF) shl 16) or
                ((buffer[offset + 3].toInt() and 0xFF) shl 24)
        }

        fun readInt16LE(buffer: ByteArray, offset: Int): Int {
            return (buffer[offset].toInt() and 0xFF) or
                ((buffer[offset + 1].toInt() and 0xFF) shl 8)
        }
    }
}
