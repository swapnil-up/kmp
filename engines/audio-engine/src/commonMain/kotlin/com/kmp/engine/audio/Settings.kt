package com.kmp.engine.audio

data class Settings(
    val triggerThreshold: Float = 0.01f,
    val releaseThreshold: Float = 0.004f,
    val tailTimeoutMs: Long = 5000L,
    val preBufferCapacity: Int = 220500,
    val storageLimitMb: Int = 2048,
    val retentionDays: Int = 14,
) {
    fun validate(): Settings {
        require(triggerThreshold in 0.0f..1.0f) { "triggerThreshold must be between 0 and 1" }
        require(releaseThreshold in 0.0f..1.0f) { "releaseThreshold must be between 0 and 1" }
        require(releaseThreshold <= triggerThreshold) { "releaseThreshold must be <= triggerThreshold" }
        require(tailTimeoutMs > 0) { "tailTimeoutMs must be positive" }
        require(preBufferCapacity > 0) { "preBufferCapacity must be positive" }
        return this
    }
}
