package com.soundsentinel.platform

import com.soundsentinel.core.audio.WavRecovery
import java.io.File
import java.io.RandomAccessFile

class WavFileWriter(
    private val file: File,
    private val sampleRate: Int = 16000,
    private val channels: Int = 1,
    private val bitsPerSample: Int = 16,
) {
    private var output: RandomAccessFile? = null
    private var totalBytes: Long = 0

    val isOpen: Boolean get() = output != null
    val fileSize: Long get() = WavRecovery.HEADER_SIZE.toLong() + totalBytes

    fun open() {
        output = RandomAccessFile(file, "rw")
        output?.write(WavRecovery.createHeader(0, sampleRate, bitsPerSample, channels))
        totalBytes = 0
    }

    fun write(samples: ShortArray) {
        val stream = output ?: return
        val byteCount = samples.size * 2
        val bytes = ByteArray(byteCount)
        for (i in samples.indices) {
            val s = samples[i].toInt()
            bytes[i * 2] = (s and 0xFF).toByte()
            bytes[i * 2 + 1] = (s shr 8 and 0xFF).toByte()
        }
        stream.write(bytes)
        totalBytes += byteCount
    }

    fun close() {
        try {
            output?.apply {
                seek(0)
                write(WavRecovery.createHeader(totalBytes.toInt(), sampleRate, bitsPerSample, channels))
                close()
            }
        } finally {
            output = null
            totalBytes = 0
        }
    }

    fun cancel() {
        try {
            output?.close()
        } finally {
            output = null
            totalBytes = 0
        }
        file.delete()
    }
}
