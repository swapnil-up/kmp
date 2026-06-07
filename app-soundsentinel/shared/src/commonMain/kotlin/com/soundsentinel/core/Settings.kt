package com.soundsentinel.core

data class Settings(
    val triggerThreshold: Float = 0.01f,
    val releaseThreshold: Float = 0.004f,
    val tailTimeoutMs: Long = 5000L,
    val preBufferCapacity: Int = 220500,
    val storageLimitMb: Int = 2048,
    val retentionDays: Int = 14,
) {
    fun validate(): Settings {
        require(triggerThreshold in 0f..1f) { "triggerThreshold must be 0..1" }
        require(releaseThreshold in 0f..1f) { "releaseThreshold must be 0..1" }
        require(triggerThreshold > releaseThreshold) { "triggerThreshold must be > releaseThreshold" }
        require(tailTimeoutMs >= 0L) { "tailTimeoutMs must be >= 0" }
        require(preBufferCapacity >= 44100) { "preBufferCapacity must be >= 44100 (1s at 44.1kHz)" }
        require(retentionDays in 1..365) { "retentionDays must be 1..365" }
        return this
    }
}
