package com.localscribe.features.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localscribe.data.TranscriptRepository
import com.localscribe.db.Transcript
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HistoryViewModel(
    private val repository: TranscriptRepository,
) : ViewModel() {

    private val _transcripts = MutableStateFlow<List<Transcript>>(emptyList())
    val transcripts: StateFlow<List<Transcript>> = _transcripts.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _transcripts.value = repository.getAll()
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            repository.delete(id)
            load()
        }
    }
}
