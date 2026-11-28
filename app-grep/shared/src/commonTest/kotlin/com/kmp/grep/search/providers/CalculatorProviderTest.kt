package com.kmp.grep.search.providers

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class CalculatorProviderTest {

    private val provider = CalculatorProvider()

    private suspend fun evaluate(query: String): String? =
        provider.search(query).firstOrNull()?.title

    @Test
    fun `evaluates simple addition`() = runTest {
        assertEquals("4", evaluate("2+2"))
    }

    @Test
    fun `evaluates subtraction and multiplication`() = runTest {
        assertEquals("6", evaluate("3*2"))
        assertEquals("7", evaluate("10-3"))
    }

    @Test
    fun `respects operator precedence`() = runTest {
        // 2 + 3 * 4 = 14, not 20.
        assertEquals("14", evaluate("2+3*4"))
    }

    @Test
    fun `evaluates parenthesised expressions`() = runTest {
        assertEquals("20", evaluate("(2+3)*4"))
    }

    @Test
    fun `evaluates division`() = runTest {
        assertEquals("5", evaluate("10/2"))
    }

    @Test
    fun `evaluates exponents`() = runTest {
        assertEquals("8", evaluate("2^3"))
    }

    @Test
    fun `evaluates modulo`() = runTest {
        assertEquals("1", evaluate("7%3"))
    }

    @Test
    fun `handles negative numbers`() = runTest {
        assertEquals("-5", evaluate("-5"))
        assertEquals("5", evaluate("2--3"))
    }

    @Test
    fun `formats whole results without a decimal point`() = runTest {
        assertEquals("8", evaluate("2+2+2+2"))
    }

    @Test
    fun `formats fractional results with limited precision`() = runTest {
        val result = evaluate("10/3")
        assertTrue(result != null, "Expected a result for 10/3")
        assertTrue(
            result!!.startsWith("3.333333"),
            "Expected a repeating decimal, got $result",
        )
    }

    @Test
    fun `ignores whitespace in the expression`() = runTest {
        assertEquals("14", evaluate("2 + 3 * 4"))
    }

    @Test
    fun `returns no result for non-mathematical queries`() = runTest {
        assertEquals(null, evaluate("hello"))
        assertEquals(null, evaluate("mom"))
    }

    @Test
    fun `returns no result for a blank query`() = runTest {
        assertEquals(null, evaluate(""))
    }

    @Test
    fun `returns no result for an expression that is too long`() = runTest {
        assertEquals(null, evaluate("1+".repeat(30)))
    }

    @Test
    fun `reports the original expression as the subtitle`() = runTest {
        val result = provider.search("2+2").first()
        assertEquals("2+2", result.subtitle)
    }

    @Test
    fun `offers a copy action for the result`() = runTest {
        val result = provider.search("2+2").first()
        assertEquals(1, result.actions.size)
        assertTrue(
            result.actions.first() is com.kmp.grep.search.SearchAction.CopyToClipboard,
            "Expected a CopyToClipboard action",
        )
    }
}
