package com.soundsentinel.core.audio

class CircularAudioBuffer(val capacity: Int) {

    private val buffer = ShortArray(capacity)
    private var head = 0
    private var count = 0

    val size: Int get() = count
    val isEmpty: Boolean get() = count == 0
    val isFull: Boolean get() = count == capacity

    fun write(sample: Short) {
        buffer[head] = sample
        head = (head + 1) % capacity
        if (count < capacity) count++
    }

    fun write(samples: ShortArray) {
        for (s in samples) {
            write(s)
        }
    }

    fun read(maxCount: Int): ShortArray {
        if (maxCount <= 0 || count == 0) return ShortArray(0)
        val actualCount = minOf(maxCount, count)
        val result = ShortArray(actualCount)
        val start = if (count < capacity) {
            count - actualCount
        } else {
            (head + capacity - actualCount) % capacity
        }
        for (i in 0 until actualCount) {
            result[i] = buffer[(start + i) % capacity]
        }
        return result
    }

    fun clear() {
        head = 0
        count = 0
    }
}
