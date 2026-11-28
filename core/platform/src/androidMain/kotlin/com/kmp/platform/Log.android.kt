package com.kmp.platform

import android.util.Log as AndroidLog

actual object Log {
    actual fun d(tag: String, message: String) {
        // `android.util.Log` is stubbed out in local unit tests and throws
        // "Method d in android.util.Log not mocked". Logging must never break
        // a test run, so failures here are swallowed.
        runCatching { AndroidLog.d(tag, message) }
    }

    actual fun i(tag: String, message: String) {
        runCatching { AndroidLog.i(tag, message) }
    }

    actual fun w(tag: String, message: String, throwable: Throwable?) {
        runCatching { AndroidLog.w(tag, message, throwable) }
    }

    actual fun e(tag: String, message: String, throwable: Throwable?) {
        runCatching { AndroidLog.e(tag, message, throwable) }
    }
}
