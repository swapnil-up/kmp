package com.localscribe.features.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localscribe.domain.TranscriptRepository
import com.localscribe.domain.TranscriptModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HistoryViewModel(
    private val repository: TranscriptRepository,
) : ViewModel() {

    private val _transcripts = MutableStateFlow<List<TranscriptModel>>(emptyList())
    val transcripts: StateFlow<List<TranscriptModel>> = _transcripts.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _transcripts.value = repository.getAll()
        }
    }

    fun rename(id: Long, newTitle: String) {
        viewModelScope.launch {
            repository.updateTitle(id, newTitle)
            load()
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            repository.delete(id)
            load()
        }
    }
}
