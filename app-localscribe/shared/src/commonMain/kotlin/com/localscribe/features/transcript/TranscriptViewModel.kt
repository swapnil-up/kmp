package com.localscribe.features.transcript

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localscribe.data.TranscriptRepository
import com.localscribe.db.Transcript
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TranscriptViewModel(
    private val repository: TranscriptRepository,
) : ViewModel() {

    private val _transcript = MutableStateFlow<Transcript?>(null)
    val transcript: StateFlow<Transcript?> = _transcript.asStateFlow()

    fun load(id: Long) {
        viewModelScope.launch {
            _transcript.value = repository.getById(id)
        }
    }
}
