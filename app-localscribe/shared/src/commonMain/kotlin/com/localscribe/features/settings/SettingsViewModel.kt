package com.localscribe.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localscribe.theme.ThemeMode
import com.localscribe.theme.ThemeRepository
import com.localscribe.transcription.ModelManager
import com.localscribe.transcription.WhisperModel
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
)

class SettingsViewModel(
    private val modelManager: ModelManager,
    private val themeRepo: ThemeRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    private var downloadJob: Job? = null
    private var _refreshKey = 0

    fun refreshKey(): Int = _refreshKey

    fun downloadModel(model: WhisperModel) {
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            try {
                _state.update { SettingsUiState(downloadingModel = model.fileName) }
                modelManager.download(model) { p ->
                    _state.update { it.copy(downloadProgress = p) }
                }
                _refreshKey++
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
            _refreshKey++
        }
    }

    fun isDownloaded(model: WhisperModel): Boolean = modelManager.isDownloaded(model)

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun getThemeMode(): ThemeMode = themeRepo.getMode()

    fun setThemeMode(mode: ThemeMode) {
        themeRepo.setMode(mode)
    }

    override fun onCleared() {
        super.onCleared()
        downloadJob?.cancel()
    }
}
