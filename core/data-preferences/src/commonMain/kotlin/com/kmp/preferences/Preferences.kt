package com.kmp.preferences

interface Preferences {
    fun getString(key: String, default: String): String
    fun putString(key: String, value: String)

    fun getInt(key: String, default: Int): Int
    fun putInt(key: String, value: Int)

    fun getBoolean(key: String, default: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)

    fun getLong(key: String, default: Long): Long
    fun putLong(key: String, value: Long)

    fun getFloat(key: String, default: Float): Float
    fun putFloat(key: String, value: Float)

    /**
     * Whether a value is stored under [key].
     *
     * This is what distinguishes a stored zero from an absent value, which
     * matters when the default and a real value happen to be equal.
     */
    fun contains(key: String): Boolean

    fun remove(key: String)
    fun clear()
}
