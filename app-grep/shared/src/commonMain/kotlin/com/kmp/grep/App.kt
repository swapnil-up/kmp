package com.kmp.grep

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.kmp.grep.search.SearchEngine
import com.kmp.grep.search.SearchResult
import com.kmp.grep.search.dispatchAction
import com.kmp.grep.ui.HomeScreen
import com.kmp.grep.ui.SearchOverlay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
fun App() {
    val searchEngine = koinInject<SearchEngine>()
    val scope = rememberCoroutineScope()

    var showSearch by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf(emptyList<SearchResult>()) }

    if (showSearch) {
        SearchOverlay(
            results = results,
            onQueryChange = { query ->
                scope.launch {
                    results = searchEngine.search(query)
                }
            },
            onAction = { action ->
                showSearch = false
                results = emptyList()
                dispatchAction(action)
            },
        )
    } else {
        HomeScreen(
            onOpenSearch = { showSearch = true },
        )
    }
}
