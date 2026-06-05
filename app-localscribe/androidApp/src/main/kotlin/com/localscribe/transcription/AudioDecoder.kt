package com.localscribe.transcription

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.ByteArrayOutputStream

interface AudioDecoder {
    fun decodeToFloats(filePath: String): FloatArray
}

class AndroidAudioDecoder : AudioDecoder {

    override fun decodeToFloats(filePath: String): FloatArray {
        val extractor = MediaExtractor().apply { setDataSource(filePath) }

        var audioTrackIndex = -1
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            if (format.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true) {
                audioTrackIndex = i
                break
            }
        }
        if (audioTrackIndex == -1) {
            extractor.release()
            throw Exception("No audio track found")
        }

        extractor.selectTrack(audioTrackIndex)
        val trackFormat = extractor.getTrackFormat(audioTrackIndex)
        val mime = trackFormat.getString(MediaFormat.KEY_MIME)!!

        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(trackFormat, null, null, 0)
        codec.start()

        val allPcm = ByteArrayOutputStream()
        val bufferInfo = MediaCodec.BufferInfo()
        var sawInputEos = false
        var sawOutputEos = false
        var outputSampleRate = 16000
        var outputChannels = 1

        while (!sawOutputEos) {
            if (!sawInputEos) {
                val inputIndex = codec.dequeueInputBuffer(10_000L)
                if (inputIndex >= 0) {
                    val inputBuf = codec.getInputBuffer(inputIndex)!!
                    val sampleSize = extractor.readSampleData(inputBuf, 0)
                    if (sampleSize < 0) {
                        codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        sawInputEos = true
                    } else {
                        codec.queueInputBuffer(inputIndex, 0, sampleSize, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }

            val outputIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
            when {
                outputIndex >= 0 -> {
                    if (bufferInfo.size > 0) {
                        val outputBuf = codec.getOutputBuffer(outputIndex)!!
                        val data = ByteArray(bufferInfo.size)
                        outputBuf.position(bufferInfo.offset)
                        outputBuf.get(data, 0, bufferInfo.size)
                        allPcm.write(data)
                    }
                    codec.releaseOutputBuffer(outputIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        sawOutputEos = true
                    }
                }
                outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    val newFormat = codec.outputFormat
                    outputSampleRate = newFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE, 16000)
                    outputChannels = newFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT, 1)
                }
            }
        }

        codec.stop()
        codec.release()
        extractor.release()

        val pcmBytes = allPcm.toByteArray()
        val floatCount = pcmBytes.size / 2
        val floatArray = FloatArray(floatCount)
        var offset = 0
        for (i in 0 until floatCount) {
            val sample = (pcmBytes[offset].toInt() and 0xFF) or (pcmBytes[offset + 1].toInt() shl 8)
            floatArray[i] = sample.toFloat() / 32768f
            offset += 2
        }

        val mono = if (outputChannels > 1) {
            val m = FloatArray(floatArray.size / outputChannels)
            for (i in m.indices) {
                var sum = 0f
                for (ch in 0 until outputChannels) {
                    sum += floatArray[i * outputChannels + ch]
                }
                m[i] = sum / outputChannels
            }
            m
        } else {
            floatArray
        }

        return if (outputSampleRate != 16000) {
            resample(mono, outputSampleRate, 16000)
        } else {
            mono
        }
    }

    private fun resample(input: FloatArray, fromRate: Int, toRate: Int): FloatArray {
        val ratio = toRate.toDouble() / fromRate.toDouble()
        val outputSize = (input.size * ratio).toInt()
        val output = FloatArray(outputSize)
        for (i in output.indices) {
            val srcPos = i / ratio
            val srcIndex = srcPos.toInt()
            val frac = srcPos - srcIndex
            if (srcIndex + 1 < input.size) {
                output[i] = (input[srcIndex] * (1.0 - frac) + input[srcIndex + 1] * frac).toFloat()
            } else {
                output[i] = input[srcIndex]
            }
        }
        return output
    }
}
