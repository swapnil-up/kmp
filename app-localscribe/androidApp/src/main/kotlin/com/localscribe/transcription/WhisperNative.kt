package com.localscribe.transcription

interface WhisperNative {
    fun initContext(modelPath: String): Long
    fun freeContext(contextPtr: Long)
    fun fullTranscribe(contextPtr: Long, audioData: FloatArray, onProgress: ((Int) -> Unit)? = null)
    fun getTextSegmentCount(contextPtr: Long): Int
    fun getTextSegment(contextPtr: Long, index: Int): String
    fun cancelTranscribe()
}

object JniWhisperNative : WhisperNative {
    init {
        System.loadLibrary("whisper")
    }

    override fun initContext(modelPath: String): Long = initContextJni(modelPath)
    override fun freeContext(contextPtr: Long) = freeContextJni(contextPtr)
    override fun fullTranscribe(contextPtr: Long, audioData: FloatArray, onProgress: ((Int) -> Unit)?) {
        val wrapper = if (onProgress != null) object : ProgressCallback {
            override fun onProgress(progress: Int) = onProgress(progress)
        } else null
        fullTranscribeJni(contextPtr, audioData, wrapper)
    }

    override fun getTextSegmentCount(contextPtr: Long): Int = getTextSegmentCountJni(contextPtr)
    override fun getTextSegment(contextPtr: Long, index: Int): String = getTextSegmentJni(contextPtr, index)
    override fun cancelTranscribe() = cancelTranscribeJni()

    private external fun initContextJni(modelPath: String): Long
    private external fun freeContextJni(contextPtr: Long)
    private external fun fullTranscribeJni(contextPtr: Long, audioData: FloatArray, callback: ProgressCallback?)
    private external fun getTextSegmentCountJni(contextPtr: Long): Int
    private external fun getTextSegmentJni(contextPtr: Long, index: Int): String
    private external fun cancelTranscribeJni()
}
