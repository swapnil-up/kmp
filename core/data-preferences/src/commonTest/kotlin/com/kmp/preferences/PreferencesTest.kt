package com.kmp.preferences

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PreferencesTest {

    @Test
    fun `default value returned for missing key`() {
        val prefs = InMemoryPreferences()
        assertEquals("default", prefs.getString("missing", "default"))
        assertEquals(42, prefs.getInt("missing", 42))
        assertEquals(true, prefs.getBoolean("missing", true))
        assertEquals(99L, prefs.getLong("missing", 99L))
        assertEquals(3.14f, prefs.getFloat("missing", 3.14f))
    }

    @Test
    fun `string round-trip`() {
        val prefs = InMemoryPreferences()
        prefs.putString("k", "hello")
        assertEquals("hello", prefs.getString("k", ""))
    }

    @Test
    fun `int round-trip`() {
        val prefs = InMemoryPreferences()
        prefs.putInt("k", 42)
        assertEquals(42, prefs.getInt("k", 0))
    }

    @Test
    fun `boolean round-trip`() {
        val prefs = InMemoryPreferences()
        prefs.putBoolean("k", true)
        assertTrue(prefs.getBoolean("k", false))
    }

    @Test
    fun `long round-trip`() {
        val prefs = InMemoryPreferences()
        prefs.putLong("k", 9999999999L)
        assertEquals(9999999999L, prefs.getLong("k", 0L))
    }

    @Test
    fun `float round-trip`() {
        val prefs = InMemoryPreferences()
        prefs.putFloat("k", 2.718f)
        assertEquals(2.718f, prefs.getFloat("k", 0f))
    }

    @Test
    fun `remove clears value`() {
        val prefs = InMemoryPreferences()
        prefs.putString("k", "v")
        prefs.remove("k")
        assertEquals("default", prefs.getString("k", "default"))
    }

    @Test
    fun `clear removes all values`() {
        val prefs = InMemoryPreferences()
        prefs.putString("a", "1")
        prefs.putInt("b", 2)
        prefs.clear()
        assertEquals("", prefs.getString("a", ""))
        assertEquals(0, prefs.getInt("b", 0))
    }
}
