package com.stridezen.platform

interface HapticDriver {
    fun pulse(durationMs: Long = 200L)
    fun stop()
}
