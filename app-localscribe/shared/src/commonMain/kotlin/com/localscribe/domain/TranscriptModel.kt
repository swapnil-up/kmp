package com.localscribe.domain

data class TranscriptModel(
    val id: Long,
    val createdAt: String,
    val title: String,
    val filename: String,
    val transcript: String,
)
