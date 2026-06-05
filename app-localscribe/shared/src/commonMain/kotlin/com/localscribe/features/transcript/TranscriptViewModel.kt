package com.localscribe.features.transcript

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localscribe.PlatformActions
import com.localscribe.domain.TranscriptRepository
import com.localscribe.domain.TranscriptModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TranscriptViewModel(
    private val repository: TranscriptRepository,
    private val platformActions: PlatformActions,
) : ViewModel() {

    private val _transcript = MutableStateFlow<TranscriptModel?>(null)
    val transcript: StateFlow<TranscriptModel?> = _transcript.asStateFlow()

    fun load(id: Long) {
        viewModelScope.launch {
            _transcript.value = repository.getById(id)
        }
    }

    fun copyToClipboard() {
        val t = _transcript.value ?: return
        platformActions.copyToClipboard(t.transcript, t.title)
        platformActions.showToast("Copied to clipboard")
    }

    fun shareText() {
        val t = _transcript.value ?: return
        val text = buildString {
            appendLine(t.title)
            appendLine(t.createdAt)
            appendLine()
            append(t.transcript)
        }
        platformActions.shareText(text, t.title)
        platformActions.showToast("Opening share sheet\u2026")
    }

    fun getExportContent(): String = _transcript.value?.transcript ?: ""
    fun getExportFilename(): String {
        val t = _transcript.value ?: return "transcript.txt"
        val safe = t.title.replace(Regex("""[^\w\- ]"""), "_").take(50)
        return "$safe.txt"
    }
}
