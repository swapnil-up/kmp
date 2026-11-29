package com.localscribe.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localscribe.theme.AppPreferences
import com.localscribe.theme.ThemeMode
import com.localscribe.transcription.ModelManager
import com.localscribe.transcription.WhisperModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val downloadingModel: String? = null,
    val downloadProgress: Float = 0f,
    val error: String? = null,
    /**
     * The models that are on the device, by file name.
     *
     * Which models are downloaded is a file-system lookup, so it cannot be
     * done while composing. It is kept in the state instead, which means
     * the screen reads a consistent snapshot and the list updates on its
     * own when a download finishes.
     */
    val downloadedModels: Set<String> = emptySet(),
)

class SettingsViewModel(
    private val modelManager: ModelManager,
    private val prefs: AppPreferences,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    private var downloadJob: Job? = null

    init {
        refreshDownloadedModels()
    }

    fun downloadModel(model: WhisperModel) {
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            try {
                _state.update { it.copy(downloadingModel = model.fileName, downloadProgress = 0f) }
                modelManager.download(model) { p ->
                    _state.update { it.copy(downloadProgress = p) }
                }
                _state.update {
                    it.copy(downloadedModels = it.downloadedModels + model.fileName)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = "Download failed: ${e.message}") }
            } finally {
                _state.update { it.copy(downloadingModel = null, downloadProgress = 0f) }
                downloadJob = null
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _state.update { it.copy(downloadingModel = null, downloadProgress = 0f) }
    }

    fun deleteModel(model: WhisperModel) {
        viewModelScope.launch {
            modelManager.delete(model)
            _state.update {
                it.copy(downloadedModels = it.downloadedModels - model.fileName)
            }
        }
    }

    /**
     * Refreshes which models are downloaded.
     *
     * The screen asks for this when it appears, because the answer can
     * change while the app is running: a download may have been interrupted,
     * or the files may have been removed.
     */
    fun refreshDownloadedModels() {
        viewModelScope.launch {
            val downloaded = modelManager.getAvailableModels()
                .filter { modelManager.isDownloaded(it) }
                .map { it.fileName }
                .toSet()

            _state.update { it.copy(downloadedModels = downloaded) }
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun getThemeMode(): ThemeMode = prefs.themeMode

    fun setThemeMode(mode: ThemeMode) {
        prefs.themeMode = mode
    }

    override fun onCleared() {
        super.onCleared()
        downloadJob?.cancel()
    }
}
