package com.soundsentinel.core.audio

object WavRecovery {
    const val HEADER_SIZE = 44

    fun createHeader(
        dataSize: Int,
        sampleRate: Int = 16000,
        bitsPerSample: Int = 16,
        channels: Int = 1,
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val header = ByteArray(HEADER_SIZE)

        header[0] = 'R'.code.toByte(); header[1] = 'I'.code.toByte()
        header[2] = 'F'.code.toByte(); header[3] = 'F'.code.toByte()
        val fileSize = HEADER_SIZE + dataSize
        writeInt32LE(header, 4, fileSize - 8)
        header[8] = 'W'.code.toByte(); header[9] = 'A'.code.toByte()
        header[10] = 'V'.code.toByte(); header[11] = 'E'.code.toByte()
        header[12] = 'f'.code.toByte(); header[13] = 'm'.code.toByte()
        header[14] = 't'.code.toByte(); header[15] = ' '.code.toByte()
        writeInt32LE(header, 16, 16)
        writeInt16LE(header, 20, 1)
        writeInt16LE(header, 22, channels)
        writeInt32LE(header, 24, sampleRate)
        writeInt32LE(header, 28, byteRate)
        writeInt16LE(header, 32, blockAlign)
        writeInt16LE(header, 34, bitsPerSample)
        header[36] = 'd'.code.toByte(); header[37] = 'a'.code.toByte()
        header[38] = 't'.code.toByte(); header[39] = 'a'.code.toByte()
        writeInt32LE(header, 40, dataSize)

        return header
    }

    fun totalFileSize(dataSize: Int): Int = HEADER_SIZE + dataSize

    fun dataSize(totalSize: Int): Int = (totalSize - HEADER_SIZE).coerceAtLeast(0)

    fun recover(bytes: ByteArray): RecoveryResult {
        if (bytes.isEmpty()) return RecoveryResult(ByteArray(0), 0, 0, false)

        if (bytes.size < HEADER_SIZE) {
            return RecoveryResult(bytes, 0, bytes.size, true)
        }

        val hasRiff = bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte()
        val hasWave = bytes[8] == 'W'.code.toByte() && bytes[9] == 'A'.code.toByte() &&
            bytes[10] == 'V'.code.toByte() && bytes[11] == 'E'.code.toByte()

        if (!hasRiff || !hasWave) {
            return RecoveryResult(bytes, 0, bytes.size, true)
        }

        val expectedDataSize = readInt32LE(bytes, 40)
        val actualAudioSize = bytes.size - HEADER_SIZE
        val wasTruncated = actualAudioSize < expectedDataSize
        val audioData = bytes.copyOfRange(HEADER_SIZE, bytes.size)

        return RecoveryResult(
            audioData = audioData,
            expectedDataSize = expectedDataSize,
            actualDataSize = actualAudioSize,
            isCorrupted = wasTruncated,
        )
    }

    data class RecoveryResult(
        val audioData: ByteArray,
        val expectedDataSize: Int,
        val actualDataSize: Int,
        val isCorrupted: Boolean,
    )

    private fun writeInt32LE(buffer: ByteArray, offset: Int, value: Int) {
        buffer[offset] = (value and 0xFF).toByte()
        buffer[offset + 1] = (value shr 8 and 0xFF).toByte()
        buffer[offset + 2] = (value shr 16 and 0xFF).toByte()
        buffer[offset + 3] = (value shr 24 and 0xFF).toByte()
    }

    private fun writeInt16LE(buffer: ByteArray, offset: Int, value: Int) {
        buffer[offset] = (value and 0xFF).toByte()
        buffer[offset + 1] = (value shr 8 and 0xFF).toByte()
    }

    private fun readInt32LE(buffer: ByteArray, offset: Int): Int {
        return (buffer[offset].toInt() and 0xFF) or
            ((buffer[offset + 1].toInt() and 0xFF) shl 8) or
            ((buffer[offset + 2].toInt() and 0xFF) shl 16) or
            ((buffer[offset + 3].toInt() and 0xFF) shl 24)
    }
}
