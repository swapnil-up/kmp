package com.kmp.grep.search

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class SearchEngineTest {

    private class FakeProvider(
        private val id: String,
        private val relevance: Float,
        private val resultCount: Int = 1,
    ) : SearchProvider {
        override suspend fun search(query: String): List<SearchResult> =
            List(resultCount) { index ->
                SearchResult(
                    id = "$id-$index",
                    title = "$id result $index",
                    type = ResultType.APP,
                    actions = emptyList(),
                    relevance = relevance,
                )
            }
    }

    @Test
    fun `returns no results for a blank query`() = runTest {
        val engine = SearchEngine(listOf(FakeProvider("a", 1f)))
        assertEquals(emptyList(), engine.search(""))
        assertEquals(emptyList(), engine.search("   "))
    }

    @Test
    fun `collects results from every provider`() = runTest {
        val engine = SearchEngine(
            listOf(
                FakeProvider("apps", 0.5f),
                FakeProvider("contacts", 0.8f),
            )
        )

        val results = engine.search("query")

        assertEquals(2, results.size)
        assertTrue(results.any { it.id.startsWith("apps") })
        assertTrue(results.any { it.id.startsWith("contacts") })
    }

    @Test
    fun `sorts results by descending relevance`() = runTest {
        val engine = SearchEngine(
            listOf(
                FakeProvider("low", 0.1f),
                FakeProvider("high", 0.9f),
                FakeProvider("mid", 0.5f),
            )
        )

        val results = engine.search("query")

        assertEquals(listOf("high", "mid", "low"), results.map { it.id.substringBefore('-') })
    }

    @Test
    fun `caps the total number of results`() = runTest {
        val engine = SearchEngine(
            listOf(
                FakeProvider("a", 0.9f, resultCount = 15),
                FakeProvider("b", 0.8f, resultCount = 15),
            )
        )

        val results = engine.search("query")

        assertEquals(20, results.size)
    }

    @Test
    fun `returns an empty list when no provider matches`() = runTest {
        val engine = SearchEngine(listOf(FakeProvider("a", 1f, resultCount = 0)))
        assertEquals(emptyList(), engine.search("query"))
    }

    @Test
    fun `handles a search with no providers`() = runTest {
        val engine = SearchEngine(emptyList())
        assertEquals(emptyList(), engine.search("query"))
    }
}
