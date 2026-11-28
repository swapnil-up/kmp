package com.kmp.grep.search

data class SearchResult(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val type: ResultType,
    val actions: List<SearchAction>,
    val relevance: Float = 0f,
)

enum class ResultType {
    CONTACT,
    APP,
    CALCULATOR,
    WEB,
}
