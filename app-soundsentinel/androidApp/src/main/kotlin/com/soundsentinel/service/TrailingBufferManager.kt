package com.soundsentinel.service

class TrailingBufferManager {
    private val buffer = mutableListOf<ShortArray>()

    fun add(frame: ShortArray) {
        synchronized(buffer) { buffer.add(frame.copyOf()) }
    }

    fun flush(block: (List<ShortArray>) -> Unit) {
        val frames = synchronized(buffer) {
            if (buffer.isEmpty()) return
            val copy = buffer.toList()
            buffer.clear()
            copy
        }
        block(frames)
    }

    fun discard() {
        synchronized(buffer) { buffer.clear() }
    }

    val isNotEmpty: Boolean get() = synchronized(buffer) { buffer.isNotEmpty() }
}
