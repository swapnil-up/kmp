package com.localscribe.features.transcribing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localscribe.clock.Clock
import com.localscribe.currentTimeIsoString
import com.localscribe.domain.TranscriptRepository
import com.localscribe.transcription.ModelManager
import com.localscribe.transcription.TranscriptionEngine
import com.localscribe.transcription.WhisperModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.TimeMark

enum class TranscribingStatus {
    Idle,
    ModelMissing,
    DownloadingModel,
    Transcribing,
    Completed,
    Error,
}

data class TranscribingUiState(
    val status: TranscribingStatus = TranscribingStatus.Idle,
    val progress: Float = 0f,
    val statusText: String = "",
    val elapsedMs: Long = 0L,
    val resultId: Long? = null,
    val error: String? = null,
    val modelDownloadProgress: Float = 0f,
)

class TranscribingViewModel(
    private val engine: TranscriptionEngine,
    private val modelManager: ModelManager,
    private val repository: TranscriptRepository,
    private val clock: Clock,
) : ViewModel() {

    private val _state = MutableStateFlow(TranscribingUiState())
    val state: StateFlow<TranscribingUiState> = _state.asStateFlow()

    private var isCancelled = false
    private var startMark: TimeMark? = null
    private var timerJob: Job? = null
    private var downloadJob: Job? = null

    private var filePath: String = ""

    fun start(filePath: String) {
        this.filePath = filePath
        viewModelScope.launch {
            // The model that is used is the smallest one that is already on
            // the device. Downloading a larger model than necessary would
            // waste the user's data and storage.
            val model = modelManager.getAvailableModels()
                .firstOrNull { modelManager.isDownloaded(it) }

            if (model == null) {
                _state.update {
                    it.copy(status = TranscribingStatus.ModelMissing)
                }
                return@launch
            }
            transcribeWithModel(model)
        }
    }

    fun downloadAndTranscribe() {
        val model = WhisperModel.DEFAULT
        _state.update {
            it.copy(status = TranscribingStatus.DownloadingModel, statusText = "Downloading ${model.name} model\u2026", modelDownloadProgress = 0f)
        }
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            try {
                modelManager.download(model) { progress ->
                    _state.update { it.copy(modelDownloadProgress = progress) }
                }
                transcribeWithModel(model)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(status = TranscribingStatus.Error, error = "Download failed: ${e.message}")
                }
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _state.update {
            it.copy(status = TranscribingStatus.Error, error = "Download cancelled")
        }
    }

    fun skipDownload() {
        _state.update {
            it.copy(status = TranscribingStatus.Error, error = "No model downloaded. Go to Settings to download a model.")
        }
    }

    private fun transcribeWithModel(model: WhisperModel) {
        val modelName = model.name
        _state.update { it.copy(status = TranscribingStatus.Transcribing, progress = 0f, statusText = "Loading $modelName model\u2026") }
        startMark = clock.markNow()
        startTimer()

        viewModelScope.launch {
            try {
                val modelPath = modelManager.getModelPath(model) ?: throw Exception("Model file not found")
                _state.update { it.copy(progress = 0.1f, statusText = "Decoding audio\u2026") }

                val result = engine.transcribe(
                    audioPath = filePath,
                    modelPath = modelPath,
                    onProgress = { progress ->
                        val text = when {
                            progress < 0.35f -> "Decoding audio\u2026"
                            progress < 0.85f -> "Transcribing\u2026"
                            else -> "Finalizing\u2026"
                        }
                        _state.update { it.copy(progress = 0.1f + 0.85f * progress, statusText = text) }
                    },
                )

                if (isCancelled) return@launch
                stopTimer()

                _state.update { it.copy(progress = 0.95f, statusText = "Saving\u2026") }

                val title = filePath.substringAfterLast("/").substringBeforeLast(".")
                val id = withContext(Dispatchers.Default) {
                    repository.insert(
                        createdAt = currentTimeIsoString(),
                        title = title,
                        filename = filePath,
                        transcript = result.text,
                    )
                }

                _state.update {
                    it.copy(
                        status = TranscribingStatus.Completed,
                        progress = 1f,
                        resultId = id,
                        statusText = "Done",
                    )
                }
            } catch (e: Exception) {
                stopTimer()
                if (!isCancelled) {
                    _state.update {
                        it.copy(status = TranscribingStatus.Error, error = e.message ?: "Transcription failed")
                    }
                }
            }
        }
    }

    fun cancel() {
        isCancelled = true
        stopTimer()
        engine.cancel()
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    private fun startTimer() {
        timerJob = viewModelScope.launch {
            while (true) {
                delay(250)
                val elapsed = startMark?.elapsedNow()?.inWholeMilliseconds ?: 0L
                _state.update { it.copy(elapsedMs = elapsed) }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
    }
}
