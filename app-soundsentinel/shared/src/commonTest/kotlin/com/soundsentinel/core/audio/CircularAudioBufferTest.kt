package com.soundsentinel.core.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertContentEquals

class CircularAudioBufferTest {

    @Test
    fun `empty buffer has size zero and is empty`() {
        val buf = CircularAudioBuffer(10)
        assertEquals(0, buf.size)
        assertTrue(buf.isEmpty)
        assertFalse(buf.isFull)
    }

    @Test
    fun `write and read single sample`() {
        val buf = CircularAudioBuffer(10)
        buf.write(42)
        assertEquals(1, buf.size)
        val data = buf.read(1)
        assertContentEquals(shortArrayOf(42), data)
    }

    @Test
    fun `write exactly capacity marks buffer full`() {
        val buf = CircularAudioBuffer(3)
        buf.write(shortArrayOf(10, 20, 30))
        assertTrue(buf.isFull)
        assertEquals(3, buf.size)
    }

    @Test
    fun `read all returns samples in order`() {
        val buf = CircularAudioBuffer(5)
        buf.write(shortArrayOf(1, 2, 3, 4, 5))
        assertContentEquals(shortArrayOf(1, 2, 3, 4, 5), buf.read(5))
    }

    @Test
    fun `overwrite oldest when buffer is full`() {
        val buf = CircularAudioBuffer(3)
        buf.write(shortArrayOf(1, 2, 3))
        buf.write(shortArrayOf(4, 5))
        assertEquals(3, buf.size)
        assertContentEquals(shortArrayOf(3, 4, 5), buf.read(3))
    }

    @Test
    fun `read returns prebuffer most recent samples`() {
        val buf = CircularAudioBuffer(7)
        buf.write(shortArrayOf(1, 2, 3, 4, 5, 6, 7))
        val prebuffer = buf.read(3)
        assertContentEquals(shortArrayOf(5, 6, 7), prebuffer)
    }

    @Test
    fun `read when buffer not full returns prebuffer`() {
        val buf = CircularAudioBuffer(10)
        buf.write(shortArrayOf(1, 2, 3, 4, 5))
        assertContentEquals(shortArrayOf(3, 4, 5), buf.read(3))
    }

    @Test
    fun `read less than count when not wrapped`() {
        val buf = CircularAudioBuffer(10)
        buf.write(shortArrayOf(10, 20, 30, 40))
        assertContentEquals(shortArrayOf(30, 40), buf.read(2))
    }

    @Test
    fun `read more than available returns all`() {
        val buf = CircularAudioBuffer(10)
        buf.write(shortArrayOf(100, 200))
        assertContentEquals(shortArrayOf(100, 200), buf.read(5))
    }

    @Test
    fun `clear resets buffer`() {
        val buf = CircularAudioBuffer(4)
        buf.write(shortArrayOf(1, 2, 3))
        buf.clear()
        assertEquals(0, buf.size)
        assertTrue(buf.isEmpty)
        assertContentEquals(ShortArray(0), buf.read(10))
    }

    @Test
    fun `read zero returns empty array`() {
        val buf = CircularAudioBuffer(5)
        buf.write(42)
        assertContentEquals(ShortArray(0), buf.read(0))
    }

    @Test
    fun `read negative returns empty array`() {
        val buf = CircularAudioBuffer(5)
        buf.write(42)
        assertContentEquals(ShortArray(0), buf.read(-1))
    }

    @Test
    fun `read from empty buffer returns empty`() {
        val buf = CircularAudioBuffer(5)
        assertContentEquals(ShortArray(0), buf.read(10))
    }

    @Test
    fun `write after overwrite maintains correctness`() {
        val buf = CircularAudioBuffer(4)
        buf.write(shortArrayOf(1, 2, 3, 4))
        buf.write(shortArrayOf(5, 6, 7, 8))
        buf.write(shortArrayOf(9, 10))
        assertContentEquals(shortArrayOf(7, 8, 9, 10), buf.read(4))
    }

    @Test
    fun `capacity at typical audio settings`() {
        val sampleRate = 16000
        val seconds = 7
        val buf = CircularAudioBuffer(sampleRate * seconds)
        assertEquals(sampleRate * seconds, buf.capacity)
        assertTrue(buf.isEmpty)

        val chunk = ShortArray(1024) { it.toShort() }
        repeat(110) { buf.write(chunk) }
        assertEquals(sampleRate * seconds, buf.size)
        assertTrue(buf.isFull)
    }
}
