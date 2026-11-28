package com.kmp.grep.search

interface SearchProvider {
    suspend fun search(query: String): List<SearchResult>
}
