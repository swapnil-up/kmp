package com.localscribe.recording

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import com.localscribe.features.recording.Recorder
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AndroidRecorder(
    private val context: Context,
) : Recorder {

    private var mediaRecorder: MediaRecorder? = null
    private var outputPath: String? = null

    override val isRunning: Boolean
        get() = mediaRecorder != null

    override fun start(): String {
        releaseExisting()

        val dir = File(context.filesDir, "recordings")
        dir.mkdirs()
        val fileName = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".m4a"
        outputPath = File(dir, fileName).absolutePath

        @Suppress("DEPRECATION")
        mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            MediaRecorder()
        }.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(outputPath)
            prepare()
            start()
        }

        return outputPath!!
    }

    override fun pause() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            mediaRecorder?.pause()
        }
    }

    override fun resume() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            mediaRecorder?.resume()
        }
    }

    override fun stop() {
        mediaRecorder?.apply {
            try {
                stop()
            } catch (_: Exception) { }
            release()
        }
        mediaRecorder = null
    }

    override fun release() {
        releaseExisting()
    }

    private fun releaseExisting() {
        mediaRecorder?.apply {
            try {
                stop()
            } catch (_: Exception) { }
            release()
        }
        mediaRecorder = null
    }
}
