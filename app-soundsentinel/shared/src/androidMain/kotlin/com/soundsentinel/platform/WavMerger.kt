package com.soundsentinel.platform

import com.soundsentinel.core.audio.WavRecovery
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object WavMerger {

    fun merge(clipPaths: List<String>, outputFile: File): Boolean {
        if (clipPaths.isEmpty()) return false

        return try {
            var totalDataSize = 0L
            val dataChunks = mutableListOf<ByteArray>()

            for (path in clipPaths) {
                val file = File(path)
                if (!file.exists()) continue
                val bytes = file.readBytes()
                if (bytes.size < WavRecovery.HEADER_SIZE) continue
                val data = bytes.copyOfRange(WavRecovery.HEADER_SIZE, bytes.size)
                totalDataSize += data.size.toLong()
                dataChunks.add(data)
            }

            if (dataChunks.isEmpty()) return false

            val sampleRate = 16000
            val bitsPerSample = 16
            val channels = 1

            val header = WavRecovery.createHeader(totalDataSize.toInt(), sampleRate, bitsPerSample, channels)

            FileOutputStream(outputFile).use { out ->
                out.write(header)
                for (chunk in dataChunks) {
                    out.write(chunk)
                }
            }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
