package com.kmp.grep.search.providers

import com.kmp.grep.search.ResultType
import com.kmp.grep.search.SearchAction
import com.kmp.grep.search.SearchProvider
import com.kmp.grep.search.SearchResult

class WebSearchProvider : SearchProvider {

    override suspend fun search(query: String): List<SearchResult> {
        if (query.isBlank()) return emptyList()
        return listOf(
            SearchResult(
                id = "web_${query.hashCode()}",
                title = "Search \"$query\" on the web",
                subtitle = "Google",
                type = ResultType.WEB,
                actions = listOf(SearchAction.WebSearch(query)),
                relevance = -1f,
            )
        )
    }
}
