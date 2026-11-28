package com.kmp.grep

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.kmp.grep.search.SearchEngine
import com.kmp.grep.ui.theme.GrepTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class MainActivity : ComponentActivity(), KoinComponent {

    private val searchEngine: SearchEngine by inject()
    private val scope = CoroutineScope(Dispatchers.Main)

    private val contactPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* granted or denied — search works without contacts permission */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)

        requestContactPermissionIfNeeded()
        handleTestIntent(intent)

        setContent {
            GrepTheme {
                App()
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        handleTestIntent(intent)
    }

    private fun handleTestIntent(intent: android.content.Intent?) {
        val action = intent?.action ?: return
        when (action) {
            "com.kmp.grep.TEST_SEARCH" -> {
                val query = intent.getStringExtra("query") ?: ""
                scope.launch { runSearch(query) }
            }
            "com.kmp.grep.TEST_RUN_ALL" -> {
                scope.launch { runAllTests() }
            }
            "com.kmp.grep.TEST_RAPID" -> {
                scope.launch { runRapidFireTest() }
            }
            "com.kmp.grep.TEST_WEB_ACTION" -> {
                val query = intent.getStringExtra("query") ?: "hello"
                Log.d("GrepTest", "=== Testing WebSearch action for '$query' ===")
                Log.d("GrepTest", "Intent URL: https://www.google.com/search?q=${java.net.URLEncoder.encode(query, "UTF-8")}")
                try {
                    com.kmp.grep.search.dispatchAction(com.kmp.grep.search.SearchAction.WebSearch(query))
                    Log.d("GrepTest", "dispatchAction succeeded")
                } catch (e: Exception) {
                    Log.e("GrepTest", "dispatchAction FAILED", e)
                }
            }
        }
    }

    private suspend fun runSearch(query: String): Long {
        val start = SystemClock.elapsedRealtime()
        val results = searchEngine.search(query)
        val elapsed = SystemClock.elapsedRealtime() - start
        if (results.isEmpty()) {
            Log.d("GrepTest", "  [${elapsed}ms] No results for '$query'")
        } else {
            results.take(5).forEach { r ->
                val actionNames = r.actions.joinToString {
                    it::class.simpleName?.substringAfterLast('.') ?: "?"
                }
                Log.d("GrepTest", "  [${elapsed}ms] [${r.type}] ${r.title} (rel=${r.relevance}) actions=[$actionNames]")
            }
            if (results.size > 5) {
                Log.d("GrepTest", "  ... +${results.size - 5} more")
            }
        }
        Log.d("GrepTest", "  Total: ${results.size} results in ${elapsed}ms")
        return elapsed
    }

    private suspend fun runRapidFireTest() {
        Log.d("GrepTest", "")
        Log.d("GrepTest", "========================================")
        Log.d("GrepTest", "      RAPID FIRE TEST (simulates typing)")
        Log.d("GrepTest", "========================================")

        val queries = listOf("m", "mo", "mom", "cam", "camera", "2", "2+", "2+2", "f", "fi", "file", "quantum physics")
        var totalTime = 0L
        var count = 0
        for (q in queries) {
            val elapsed = runSearch(q)
            totalTime += elapsed
            count++
        }
        Log.d("GrepTest", "")
        Log.d("GrepTest", "Avg: ${totalTime / count}ms per query (${count} queries)")
        Log.d("GrepTest", "========================================")
    }

    private suspend fun runAllTests() {
        Log.d("GrepTest", "")
        Log.d("GrepTest", "========================================")
        Log.d("GrepTest", "         GREP TEST SUITE")
        Log.d("GrepTest", "========================================")

        Log.d("GrepTest", "")
        Log.d("GrepTest", "> TEST 1: App search 'file'")
        runSearch("file")

        Log.d("GrepTest", "")
        Log.d("GrepTest", "> TEST 2: App search 'camera'")
        runSearch("camera")

        Log.d("GrepTest", "")
        Log.d("GrepTest", "> TEST 3: Calculator '2+2'")
        runSearch("2+2")

        Log.d("GrepTest", "")
        Log.d("GrepTest", "> TEST 4: Calculator '(10+5)*3'")
        runSearch("(10+5)*3")

        Log.d("GrepTest", "")
        Log.d("GrepTest", "> TEST 5: Contact search 'mom'")
        runSearch("mom")

        Log.d("GrepTest", "")
        Log.d("GrepTest", "> TEST 6: Web fallback 'quantum physics'")
        runSearch("quantum physics")

        Log.d("GrepTest", "")
        Log.d("GrepTest", "> TEST 7: Mixed 'm'")
        runSearch("m")

        Log.d("GrepTest", "")
        Log.d("GrepTest", "========================================")
        Log.d("GrepTest", "         ALL TESTS COMPLETE")
        Log.d("GrepTest", "========================================")
    }

    private fun requestContactPermissionIfNeeded() {
        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.READ_CONTACTS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            contactPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }
}
