package com.soundsentinel.core.audio

import kotlin.test.Test
import kotlin.test.assertEquals

class SignalAnalyzerTest {

    private val tolerance = 0.001f

    @Test
    fun `empty array returns zero`() {
        assertEquals(0.0f, SignalAnalyzer.level(ShortArray(0)))
    }

    @Test
    fun `all zeros returns zero`() {
        assertEquals(0.0f, SignalAnalyzer.level(ShortArray(100)))
    }

    @Test
    fun `single sample at max`() {
        val level = SignalAnalyzer.level(shortArrayOf(32767))
        assertEquals(1.0f, level, tolerance)
    }

    @Test
    fun `single sample at min`() {
        val level = SignalAnalyzer.level(shortArrayOf(-32768))
        assertEquals(1.0f, level, 0.0011f)
    }

    @Test
    fun `single sample at half max`() {
        val level = SignalAnalyzer.level(shortArrayOf(16384))
        assertEquals(0.5f, level, tolerance)
    }

    @Test
    fun `constant value produces matching rms`() {
        val samples = ShortArray(100) { 10000.toShort() }
        val expected = (10000.0f / 32767.0f)
        assertEquals(expected, SignalAnalyzer.level(samples), tolerance)
    }

    @Test
    fun `alternating positive and negative`() {
        val samples = shortArrayOf(32767, -32767, 32767, -32767)
        val level = SignalAnalyzer.level(samples)
        assertEquals(1.0f, level, tolerance)
    }

    @Test
    fun `deterministic same input same output`() {
        val samples = shortArrayOf(1000, 2000, 3000, -1000, -2000, -3000)
        val first = SignalAnalyzer.level(samples)
        repeat(5) {
            assertEquals(first, SignalAnalyzer.level(samples), tolerance)
        }
    }

    @Test
    fun `sine wave rms expectation`() {
        val amplitude = 20000.0
        val samples = ShortArray(1000) { i ->
            (amplitude * kotlin.math.sin(i * 2.0 * kotlin.math.PI / 100.0)).toInt().toShort()
        }
        val expected = (amplitude / kotlin.math.sqrt(2.0)).toFloat() / 32767.0f
        assertEquals(expected, SignalAnalyzer.level(samples), 0.01f)
    }
}
