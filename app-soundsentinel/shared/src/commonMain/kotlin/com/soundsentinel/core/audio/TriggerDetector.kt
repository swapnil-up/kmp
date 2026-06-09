package com.soundsentinel.core.audio

class TriggerDetector(
    triggerThreshold: Float,
    releaseThreshold: Float,
    val smoothingWindow: Int = 10,
    val holdFrames: Int = 0,
    val noiseFloor: Float = 0.0f,
) {
    var triggerThreshold: Float = triggerThreshold
        private set
    var releaseThreshold: Float = releaseThreshold
        private set

    init {
        require(triggerThreshold > releaseThreshold) {
            "triggerThreshold ($triggerThreshold) must be > releaseThreshold ($releaseThreshold)"
        }
        require(smoothingWindow >= 1) { "smoothingWindow must be >= 1" }
        require(holdFrames >= 0) { "holdFrames must be >= 0" }
        require(noiseFloor >= 0.0f) { "noiseFloor must be >= 0" }
    }

    private val ring = FloatArray(smoothingWindow)
    private var head = 0
    private var count = 0
    private var sum = 0.0f
    private var holdRemaining = 0

    var isTriggered: Boolean = false
        private set

    var smoothedLevel: Float = 0.0f
        private set

    fun process(level: Float): Boolean {
        sum -= ring[head]
        ring[head] = level
        sum += level
        head = (head + 1) % smoothingWindow
        if (count < smoothingWindow) count++
        smoothedLevel = sum / count

        val effectiveLevel = (smoothedLevel - noiseFloor).coerceAtLeast(0.0f)

        if (!isTriggered) {
            if (effectiveLevel >= triggerThreshold) {
                isTriggered = true
                holdRemaining = holdFrames
            }
        } else {
            if (holdRemaining > 0) {
                holdRemaining--
            } else if (effectiveLevel <= releaseThreshold) {
                isTriggered = false
            }
        }

        return isTriggered
    }

    fun reset() {
        ring.fill(0.0f)
        head = 0
        count = 0
        sum = 0.0f
        isTriggered = false
        smoothedLevel = 0.0f
        holdRemaining = 0
    }

    fun updateThresholds(trigger: Float, release: Float) {
        require(trigger > release) {
            "triggerThreshold ($trigger) must be > releaseThreshold ($release)"
        }
        triggerThreshold = trigger
        releaseThreshold = release
    }
}
