package org.incrementalemom.timer

import com.kmp.preferences.Preferences

class InMemoryPreferences : Preferences {
    private val store = mutableMapOf<String, Any>()

    override fun getString(key: String, default: String): String =
        store.getOrDefault(key, default) as String

    override fun putString(key: String, value: String) { store[key] = value }

    override fun getInt(key: String, default: Int): Int =
        (store[key] as? Int) ?: default

    override fun putInt(key: String, value: Int) { store[key] = value }

    override fun getBoolean(key: String, default: Boolean): Boolean =
        (store[key] as? Boolean) ?: default

    override fun putBoolean(key: String, value: Boolean) { store[key] = value }

    override fun getLong(key: String, default: Long): Long =
        (store[key] as? Long) ?: default

    override fun putLong(key: String, value: Long) { store[key] = value }

    override fun getFloat(key: String, default: Float): Float =
        (store[key] as? Float) ?: default

    override fun putFloat(key: String, value: Float) { store[key] = value }

    override fun contains(key: String): Boolean = store.containsKey(key)

    override fun remove(key: String) { store.remove(key) }
    override fun clear() { store.clear() }
}
