package com.soundsentinel.core.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TriggerDetectorTest {

    @Test
    fun `initial state is not triggered`() {
        val d = TriggerDetector(triggerThreshold = 0.5f, releaseThreshold = 0.3f)
        assertFalse(d.isTriggered)
    }

    @Test
    fun `level below threshold does not trigger`() {
        val d = TriggerDetector(0.5f, 0.3f, smoothingWindow = 1)
        repeat(10) { d.process(0.1f) }
        assertFalse(d.isTriggered)
    }

    @Test
    fun `level at threshold triggers`() {
        val d = TriggerDetector(0.5f, 0.3f, smoothingWindow = 1)
        assertTrue(d.process(0.5f))
    }

    @Test
    fun `level above threshold triggers`() {
        val d = TriggerDetector(0.5f, 0.3f, smoothingWindow = 1)
        assertTrue(d.process(0.9f))
    }

    @Test
    fun `hysteresis holds triggered above release threshold`() {
        val d = TriggerDetector(0.5f, 0.3f, smoothingWindow = 1)
        d.process(0.9f)
        assertTrue(d.isTriggered)
        assertTrue(d.process(0.4f))
        assertTrue(d.isTriggered)
    }

    @Test
    fun `trigger releases when level drops below release threshold`() {
        val d = TriggerDetector(0.5f, 0.3f, smoothingWindow = 1)
        d.process(0.9f)
        assertTrue(d.isTriggered)
        assertFalse(d.process(0.0f))
        assertFalse(d.isTriggered)
    }

    @Test
    fun `full trigger-release cycle`() {
        val d = TriggerDetector(0.5f, 0.3f, smoothingWindow = 1)
        assertFalse(d.process(0.1f))
        assertTrue(d.process(0.9f))
        assertTrue(d.process(0.4f))
        assertFalse(d.process(0.0f))
        assertFalse(d.process(0.1f))
    }

    @Test
    fun `smoothing prevents brief spikes from triggering`() {
        val d = TriggerDetector(0.5f, 0.3f, smoothingWindow = 5)
        repeat(4) { d.process(0.0f) }
        assertFalse(d.isTriggered)
        d.process(1.0f)
        assertEquals(0.2f, d.smoothedLevel, 0.001f)
        assertFalse(d.isTriggered)
    }

    @Test
    fun `sustained high level overcomes smoothing`() {
        val d = TriggerDetector(0.5f, 0.3f, smoothingWindow = 5)
        repeat(5) { d.process(1.0f) }
        assertTrue(d.isTriggered)
    }

    @Test
    fun `smoothing delays release`() {
        val d = TriggerDetector(0.5f, 0.3f, smoothingWindow = 3)
        d.process(1.0f); d.process(1.0f); d.process(1.0f)
        assertTrue(d.isTriggered)

        d.process(0.0f)
        assertTrue(d.isTriggered, "still has 2 high in window")

        d.process(0.0f)
        assertTrue(d.isTriggered, "still has 1 high in window")

        d.process(0.0f)
        assertFalse(d.isTriggered, "all high values aged out")
    }

    @Test
    fun `noise floor subtracts from effective level`() {
        val d = TriggerDetector(0.5f, 0.3f, smoothingWindow = 1, noiseFloor = 0.25f)
        d.process(1.0f)
        assertEquals(1.0f, d.smoothedLevel, 0.001f)
        assertTrue(d.isTriggered, "1.0 - 0.25 = 0.75 >= 0.5")
    }

    @Test
    fun `noise floor prevents false trigger from ambient`() {
        val d = TriggerDetector(0.5f, 0.3f, smoothingWindow = 1, noiseFloor = 0.3f)
        d.process(0.4f)
        assertEquals(0.4f, d.smoothedLevel, 0.001f)
        assertFalse(d.isTriggered, "0.4 - 0.3 = 0.1 < 0.5")
    }

    @Test
    fun `noise floor affects release`() {
        val d = TriggerDetector(0.5f, 0.3f, smoothingWindow = 1, noiseFloor = 0.2f)
        d.process(1.0f)
        assertTrue(d.isTriggered)
        d.process(0.0f)
        assertEquals(0.0f, d.smoothedLevel, 0.001f)
        assertFalse(d.isTriggered, "effective = 0.0 - 0.2 = 0.0 <= 0.3")
    }

    @Test
    fun `reset restores initial state`() {
        val d = TriggerDetector(0.5f, 0.3f, smoothingWindow = 3)
        d.process(1.0f); d.process(1.0f); d.process(1.0f)
        assertTrue(d.isTriggered)
        assertEquals(1.0f, d.smoothedLevel)

        d.reset()
        assertFalse(d.isTriggered)
        assertEquals(0.0f, d.smoothedLevel)

        d.process(0.1f)
        assertFalse(d.isTriggered)
    }

    @Test
    fun `rejects trigger threshold not greater than release`() {
        assertFailsWith<IllegalArgumentException> {
            TriggerDetector(0.3f, 0.5f)
        }
    }

    @Test
    fun `rejects equal trigger and release thresholds`() {
        assertFailsWith<IllegalArgumentException> {
            TriggerDetector(0.5f, 0.5f)
        }
    }

    @Test
    fun `rejects zero smoothing window`() {
        assertFailsWith<IllegalArgumentException> {
            TriggerDetector(0.5f, 0.3f, smoothingWindow = 0)
        }
    }

    @Test
    fun `rejects negative noise floor`() {
        assertFailsWith<IllegalArgumentException> {
            TriggerDetector(0.5f, 0.3f, noiseFloor = -0.1f)
        }
    }
}
