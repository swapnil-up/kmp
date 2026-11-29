package com.kmp.modelstore

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PreferencesModelRegistryTest {

    private class FakePreferences : com.kmp.preferences.Preferences {
        private val store = mutableMapOf<String, Any>()

        override fun getString(key: String, default: String): String = store[key] as? String ?: default
        override fun putString(key: String, value: String) { store[key] = value }
        override fun getInt(key: String, default: Int): Int = store[key] as? Int ?: default
        override fun putInt(key: String, value: Int) { store[key] = value }
        override fun getBoolean(key: String, default: Boolean): Boolean = store[key] as? Boolean ?: default
        override fun putBoolean(key: String, value: Boolean) { store[key] = value }
        override fun getLong(key: String, default: Long): Long = store[key] as? Long ?: default
        override fun putLong(key: String, value: Long) { store[key] = value }
        override fun getFloat(key: String, default: Float): Float = store[key] as? Float ?: default
        override fun putFloat(key: String, value: Float) { store[key] = value }
        override fun contains(key: String): Boolean = store.containsKey(key)
        override fun remove(key: String) { store.remove(key) }
        override fun clear() { store.clear() }
    }

    private fun manifest(id: String = "model", version: String = "1") = ModelManifest(
        id = id,
        version = version,
        url = "https://example.com/$id.bin",
        sha256 = "a".repeat(64),
        sizeBytes = 1024,
        filename = "$id.bin",
    )

    @Test
    fun `an unknown model has no timestamp`() = runTest {
        val registry = PreferencesModelRegistry(FakePreferences())
        assertNull(registry.lastUsed(manifest()))
    }

    @Test
    fun `recording a model stores its size and timestamp`() = runTest {
        val registry = PreferencesModelRegistry(FakePreferences())
        val model = manifest()

        registry.record(model, 2048L, 1234L)

        assertEquals(2048L, registry.sizeOf(model))
        assertEquals(1234L, registry.lastUsed(model))
    }

    @Test
    fun `touching a model updates the timestamp but not the size`() = runTest {
        val registry = PreferencesModelRegistry(FakePreferences())
        val model = manifest()

        registry.record(model, 2048L, 1234L)
        registry.touch(model, 5678L)

        assertEquals(5678L, registry.lastUsed(model))
        assertEquals(2048L, registry.sizeOf(model))
    }

    @Test
    fun `a model of a different version is a different entry`() = runTest {
        val registry = PreferencesModelRegistry(FakePreferences())

        registry.record(manifest(version = "1"), 100L, 1L)

        assertEquals(100L, registry.sizeOf(manifest(version = "1")))
        assertNull(registry.sizeOf(manifest(version = "2")))
    }

    @Test
    fun `forgetting a model removes it`() = runTest {
        val registry = PreferencesModelRegistry(FakePreferences())
        val model = manifest()

        registry.record(model, 2048L, 1234L)
        registry.forget(model)

        assertNull(registry.sizeOf(model))
        assertNull(registry.lastUsed(model))
    }

    @Test
    fun `clearing removes everything`() = runTest {
        val registry = PreferencesModelRegistry(FakePreferences())

        registry.record(manifest(id = "first"), 100L, 1L)
        registry.record(manifest(id = "second"), 200L, 2L)
        registry.clear()

        assertNull(registry.sizeOf(manifest(id = "first")))
        assertNull(registry.sizeOf(manifest(id = "second")))
    }
}
