package com.localscribe.features.recording

interface Recorder {
    fun start(): String
    fun pause()
    fun resume()
    fun stop()
    fun release()
    val isRunning: Boolean
}
