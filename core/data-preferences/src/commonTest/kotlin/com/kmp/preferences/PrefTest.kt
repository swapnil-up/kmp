package com.kmp.preferences

import kotlin.test.Test
import kotlin.test.assertEquals

class PrefTest {

    @Test
    fun `intPref defaults and round-trip`() {
        val prefs = InMemoryPreferences()
        var x by intPref(prefs, "x", 42)
        assertEquals(42, x)
        x = 99
        assertEquals(99, prefs.getInt("x", 0))
    }

    @Test
    fun `longPref defaults and round-trip`() {
        val prefs = InMemoryPreferences()
        var x by longPref(prefs, "x", 100L)
        assertEquals(100L, x)
        x = 200L
        assertEquals(200L, prefs.getLong("x", 0L))
    }

    @Test
    fun `floatPref defaults and round-trip`() {
        val prefs = InMemoryPreferences()
        var x by floatPref(prefs, "x", 1.5f)
        assertEquals(1.5f, x)
        x = 3.0f
        assertEquals(3.0f, prefs.getFloat("x", 0f))
    }

    @Test
    fun `booleanPref defaults and round-trip`() {
        val prefs = InMemoryPreferences()
        var x by booleanPref(prefs, "x", true)
        assertEquals(true, x)
        x = false
        assertEquals(false, prefs.getBoolean("x", true))
    }

    @Test
    fun `stringPref defaults and round-trip`() {
        val prefs = InMemoryPreferences()
        var x by stringPref(prefs, "x", "default")
        assertEquals("default", x)
        x = "hello"
        assertEquals("hello", prefs.getString("x", ""))
    }

    private enum class TestEnum { ALPHA, BETA, GAMMA }

    @Test
    fun `enumPref defaults and round-trip`() {
        val prefs = InMemoryPreferences()
        var x by enumPref(prefs, "x", TestEnum.ALPHA)
        assertEquals(TestEnum.ALPHA, x)
        x = TestEnum.BETA
        assertEquals(TestEnum.BETA.name, prefs.getString("x", ""))
    }

    @Test
    fun `enumPref falls back to default on invalid stored value`() {
        val prefs = InMemoryPreferences()
        prefs.putString("x", "INVALID")
        val x by enumPref(prefs, "x", TestEnum.GAMMA)
        assertEquals(TestEnum.GAMMA, x)
    }
}
