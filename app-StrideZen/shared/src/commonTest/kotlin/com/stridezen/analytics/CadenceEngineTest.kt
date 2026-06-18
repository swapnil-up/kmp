package com.stridezen.analytics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.math.sin
import kotlin.math.PI

class CadenceEngineTest {

    private fun generateSteps(
        spm: Float,
        durationSec: Float,
        sampleRateHz: Int = 50,
        noiseAmplitude: Float = 0.3f,
        stepAmplitude: Float = 2.5f
    ): List<AccelerometerSample> {
        val samples = mutableListOf<AccelerometerSample>()
        val totalSamples = (durationSec * sampleRateHz).toInt()
        val gravity = 9.81f
        val stepHz = spm / 60f
        var tMs = 0L
        val rng = SimpleRng(42)

        for (i in 0 until totalSamples) {
            val t = i.toFloat() / sampleRateHz
            val stepSignal = sin(2f * PI.toFloat() * stepHz * t) * stepAmplitude
            val noise = (rng.next() - 0.5f) * 2f * noiseAmplitude
            val accel = gravity + stepSignal + noise
            samples.add(
                AccelerometerSample(
                    x = accel * 0.4f,
                    y = accel * 0.3f,
                    z = accel * 0.8f,
                    timestampMs = tMs
                )
            )
            tMs += (1000L / sampleRateHz)
        }
        return samples
    }

    @Test
    fun `detects 180 spm from synthetic data`() {
        val engine = CadenceEngine()
        val samples = generateSteps(spm = 180f, durationSec = 10f)

        val lastSpm = samples.fold(0f) { _, sample ->
            engine.processSample(sample.x, sample.y, sample.z, sample.timestampMs)
        }

        assertTrue(lastSpm in 160f..200f, "Expected ~180 SPM, got $lastSpm")
    }

    @Test
    fun `detects 155 spm from synthetic data`() {
        val engine = CadenceEngine()
        val samples = generateSteps(spm = 155f, durationSec = 10f)

        val lastSpm = samples.fold(0f) { _, sample ->
            engine.processSample(sample.x, sample.y, sample.z, sample.timestampMs)
        }

        assertTrue(lastSpm in 140f..175f, "Expected ~155 SPM, got $lastSpm")
    }

    @Test
    fun `returns zero spm when no motion`() {
        val engine = CadenceEngine()
        val samples = List(500) { i ->
            AccelerometerSample(0f, 0f, 9.81f, i * 20L)
        }

        val lastSpm = samples.fold(0f) { _, sample ->
            engine.processSample(sample.x, sample.y, sample.z, sample.timestampMs)
        }

        assertEquals(0f, lastSpm, "Should detect no steps when stationary")
    }

    @Test
    fun `cadence stabilizes after initial window fills`() {
        val engine = CadenceEngine()
        val samples = generateSteps(spm = 180f, durationSec = 10f)

        val spmBySecond = mutableListOf<Float>()
        var lastSpm = 0f
        for ((i, sample) in samples.withIndex()) {
            lastSpm = engine.processSample(sample.x, sample.y, sample.z, sample.timestampMs)
            if (i % 50 == 0) spmBySecond.add(lastSpm)
        }

        val firstHalf = spmBySecond.take(spmBySecond.size / 2)
        val secondHalf = spmBySecond.drop(spmBySecond.size / 2)
        val lateAvg = secondHalf.average()

        assertTrue(lateAvg > 150f, "Late window average SPM should converge near 180, got $lateAvg")
    }

    @Test
    fun `reset clears engine state`() {
        val engine = CadenceEngine()
        val samples = generateSteps(spm = 180f, durationSec = 5f)

        samples.forEach { sample ->
            engine.processSample(sample.x, sample.y, sample.z, sample.timestampMs)
        }

        engine.reset()

        val stationary = List(200) { i ->
            AccelerometerSample(0f, 0f, 9.81f, i * 20L)
        }

        val spm = stationary.fold(0f) { _, sample ->
            engine.processSample(sample.x, sample.y, sample.z, sample.timestampMs)
        }

        assertEquals(0f, spm, "Reset engine should report 0 SPM when stationary")
    }

    @Test
    fun `handles noisy samples without false positives`() {
        val engine = CadenceEngine(
            thresholdMultiplier = 3.0f
        )
        val rng = SimpleRng(99)
        val noisySamples = List(500) { i ->
            val noise = (rng.next() - 0.5f) * 4f
            AccelerometerSample(noise, noise, 9.81f + noise, i * 20L)
        }

        val spm = noisySamples.fold(0f) { _, sample ->
            engine.processSample(sample.x, sample.y, sample.z, sample.timestampMs)
        }

        assertEquals(0f, spm, "Pure noise without step pattern should yield 0 SPM")
    }
}

class SimpleRng(private var seed: Int) {
    fun next(): Float {
        seed = (seed * 1103515245 + 12345) and 0x7fffffff
        return seed.toFloat() / 0x7fffffff
    }
}
