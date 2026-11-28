package com.kmp.grep

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.kmp.grep.search.SearchEngine
import com.kmp.grep.search.dispatchAction
import com.kmp.grep.search.SearchAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class TestBroadcastReceiver : BroadcastReceiver(), KoinComponent {

    private val searchEngine: SearchEngine by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                when (intent.action) {
                    "com.kmp.grep.TEST_SEARCH" -> {
                        val query = intent.getStringExtra("query") ?: ""
                        runSearch(query)
                    }
                    "com.kmp.grep.TEST_RUN_ALL" -> {
                        runAllTests()
                    }
                    "com.kmp.grep.TEST_WEB_ACTION" -> {
                        val query = intent.getStringExtra("query") ?: "hello world"
                        Log.d("GrepTest", "=== Testing WebSearch action for '$query' ===")
                        Log.d("GrepTest", "Intent would be: https://www.google.com/search?q=${java.net.URLEncoder.encode(query ?: "", "UTF-8")}")
                        dispatchAction(SearchAction.WebSearch(query))
                        Log.d("GrepTest", "=== WebSearch action dispatched ===")
                    }
                }
            } catch (e: Exception) {
                Log.e("GrepTest", "Test failed", e)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun runSearch(query: String) {
        Log.d("GrepTest", "=== Search: '$query' ===")
        val results = searchEngine.search(query)
        if (results.isEmpty()) {
            Log.d("GrepTest", "  No results")
        } else {
            results.forEach { r ->
                val actions = r.actions.joinToString { it::class.simpleName?.substringAfterLast('.') ?: "?" }
                Log.d("GrepTest", "  [${r.type}] ${r.title} (relevance=${r.relevance}) actions=[$actions]")
                if (r.subtitle != null) {
                    Log.d("GrepTest", "    subtitle: ${r.subtitle}")
                }
            }
        }
        Log.d("GrepTest", "=== Total: ${results.size} results ===")
    }

    private suspend fun runAllTests() {
        Log.d("GrepTest", "")
        Log.d("GrepTest", "╔══════════════════════════════════════╗")
        Log.d("GrepTest", "║       GREP TEST SUITE                ║")
        Log.d("GrepTest", "╚══════════════════════════════════════╝")

        // Test 1: App search
        Log.d("GrepTest", "")
        Log.d("GrepTest", "▶ TEST 1: App search 'file'")
        runSearch("file")

        // Test 2: App search - camera
        Log.d("GrepTest", "")
        Log.d("GrepTest", "▶ TEST 2: App search 'camera'")
        runSearch("camera")

        // Test 3: Calculator
        Log.d("GrepTest", "")
        Log.d("GrepTest", "▶ TEST 3: Calculator '2+2'")
        runSearch("2+2")

        // Test 4: Calculator complex
        Log.d("GrepTest", "")
        Log.d("GrepTest", "▶ TEST 4: Calculator '(10+5)*3'")
        runSearch("(10+5)*3")

        // Test 5: Contact search
        Log.d("GrepTest", "")
        Log.d("GrepTest", "▶ TEST 5: Contact search 'mom'")
        runSearch("mom")

        // Test 6: Web search (fallback)
        Log.d("GrepTest", "")
        Log.d("GrepTest", "▶ TEST 6: Web fallback 'quantum physics'")
        runSearch("quantum physics")

        // Test 7: Mixed results
        Log.d("GrepTest", "")
        Log.d("GrepTest", "▶ TEST 7: Mixed 'm'")
        runSearch("m")

        Log.d("GrepTest", "")
        Log.d("GrepTest", "╔══════════════════════════════════════╗")
        Log.d("GrepTest", "║       ALL TESTS COMPLETE             ║")
        Log.d("GrepTest", "╚══════════════════════════════════════╝")
    }
}
