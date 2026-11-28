package com.kmp.grep.search

import com.kmp.platform.Log
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class SearchEngine(private val providers: List<SearchProvider>) {

    companion object {
        private const val MAX_TOTAL_RESULTS = 20
    }

    suspend fun search(query: String): List<SearchResult> {
        if (query.isBlank()) return emptyList()
        Log.d("GrepEngine", "search('$query') with ${providers.size} providers")
        return coroutineScope {
            providers
                .map { async { it.search(query) } }
                .awaitAll()
                .flatten()
                .sortedByDescending { it.relevance }
                .take(MAX_TOTAL_RESULTS)
        }
    }
}
