package com.kmp.grep.search.providers

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import com.kmp.grep.search.ResultType
import com.kmp.grep.search.SearchAction
import com.kmp.grep.search.SearchProvider
import com.kmp.grep.search.SearchResult

class AndroidAppSearchProvider(
    private val context: Context,
) : SearchProvider {

    private val pm: PackageManager get() = context.packageManager

    private val launcherApps: List<Triple<String, String, List<String>>> by lazy {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .map { ri ->
                val label = ri.loadLabel(pm).toString()
                val pkg = ri.activityInfo.packageName
                val words = label.lowercase().split(Regex("\\W+")).filter { it.isNotEmpty() }
                Triple(label, pkg, words)
            }
            .filter { (label, pkg, _) ->
                label.isNotBlank() && !pkg.startsWith("com.google.android.apps.nexuslauncher")
            }
    }

    override suspend fun search(query: String): List<SearchResult> {
        if (query.isBlank()) return emptyList()
        val q = query.lowercase()

        val results = launcherApps
            .filter { (label, pkg, words) ->
                label.lowercase().contains(q) ||
                    pkg.lowercase().contains(q) ||
                    words.any { it.startsWith(q) || q.startsWith(it) }
            }
            .sortedWith(
                compareBy<Triple<String, String, List<String>>> { (label, _, _) ->
                    when {
                        label.equals(query, ignoreCase = true) -> 0
                        label.lowercase().startsWith(q) -> 1
                        label.lowercase().contains(q) -> 2
                        else -> 3
                    }
                }.thenBy { (label, _, _) -> label.lowercase() }
            )
            .take(15)
            .mapIndexed { index, (label, pkg, _) ->
                val exact = label.equals(query, ignoreCase = true)
                val starts = label.lowercase().startsWith(q)
                val contains = label.lowercase().contains(q)

                SearchResult(
                    id = "app_$pkg",
                    title = label,
                    subtitle = null,
                    type = ResultType.APP,
                    actions = listOf(SearchAction.OpenApp(pkg)),
                    relevance = when {
                        exact -> 0.95f
                        starts -> 0.88f
                        contains -> 0.80f
                        else -> 0.72f - (index * 0.005f)
                    },
                )
            }

        Log.d("GrepApps", "query='$query' => ${results.size} results: ${results.map { it.title }}")
        return results
    }
}
