package com.soundsentinel.platform

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder

class AudioRecorder(
    private val sampleRate: Int = 16000,
    private val channelConfig: Int = AudioFormat.CHANNEL_IN_MONO,
    private val audioFormat: Int = AudioFormat.ENCODING_PCM_16BIT,
    private val bufferSizeMultiplier: Int = 2,
) {
    private var audioRecord: AudioRecord? = null
    private var readBuffer: ShortArray? = null

    val isRecording: Boolean
        get() = audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING

    fun start() {
        val minBufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        if (minBufferSize <= 0) throw RuntimeException("AudioRecord cannot determine buffer size")

        val bufferSize = minBufferSize * bufferSizeMultiplier
        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            channelConfig,
            audioFormat,
            bufferSize,
        )
        readBuffer = ShortArray(minBufferSize / 2)
        audioRecord?.startRecording()
    }

    fun read(): ShortArray? {
        val buf = readBuffer ?: return null
        val record = audioRecord ?: return null
        val samplesRead = record.read(buf, 0, buf.size)
        if (samplesRead <= 0) return null
        if (samplesRead < buf.size) buf.fill(0, samplesRead, buf.size)
        return buf
    }

    fun stop() {
        try {
            audioRecord?.apply {
                if (recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    stop()
                }
                release()
            }
        } finally {
            audioRecord = null
            readBuffer = null
        }
    }
}
