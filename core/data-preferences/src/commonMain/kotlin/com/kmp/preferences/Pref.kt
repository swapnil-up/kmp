package com.kmp.preferences

import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

fun intPref(prefs: Preferences, key: String, default: Int): ReadWriteProperty<Any?, Int> =
    object : ReadWriteProperty<Any?, Int> {
        override fun getValue(thisRef: Any?, property: KProperty<*>): Int =
            prefs.getInt(key, default)
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Int) {
            prefs.putInt(key, value)
        }
    }

fun longPref(prefs: Preferences, key: String, default: Long): ReadWriteProperty<Any?, Long> =
    object : ReadWriteProperty<Any?, Long> {
        override fun getValue(thisRef: Any?, property: KProperty<*>): Long =
            prefs.getLong(key, default)
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Long) {
            prefs.putLong(key, value)
        }
    }

fun floatPref(prefs: Preferences, key: String, default: Float): ReadWriteProperty<Any?, Float> =
    object : ReadWriteProperty<Any?, Float> {
        override fun getValue(thisRef: Any?, property: KProperty<*>): Float =
            prefs.getFloat(key, default)
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Float) {
            prefs.putFloat(key, value)
        }
    }

fun booleanPref(prefs: Preferences, key: String, default: Boolean): ReadWriteProperty<Any?, Boolean> =
    object : ReadWriteProperty<Any?, Boolean> {
        override fun getValue(thisRef: Any?, property: KProperty<*>): Boolean =
            prefs.getBoolean(key, default)
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Boolean) {
            prefs.putBoolean(key, value)
        }
    }

fun stringPref(prefs: Preferences, key: String, default: String): ReadWriteProperty<Any?, String> =
    object : ReadWriteProperty<Any?, String> {
        override fun getValue(thisRef: Any?, property: KProperty<*>): String =
            prefs.getString(key, default)
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: String) {
            prefs.putString(key, value)
        }
    }

inline fun <reified T : Enum<T>> enumPref(
    prefs: Preferences,
    key: String,
    default: T
): ReadWriteProperty<Any?, T> = object : ReadWriteProperty<Any?, T> {
    override fun getValue(thisRef: Any?, property: KProperty<*>): T {
        return prefs.getString(key, default.name).let { name ->
            enumValues<T>().find { it.name == name } ?: default
        }
    }
    override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
        prefs.putString(key, value.name)
    }
}
