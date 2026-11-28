package com.kmp.platform

import platform.Foundation.NSLog

actual object Log {
    actual fun d(tag: String, message: String) {
        NSLog("[%@] %@", tag, message)
    }

    actual fun i(tag: String, message: String) {
        NSLog("[%@] %@", tag, message)
    }

    actual fun w(tag: String, message: String, throwable: Throwable?) {
        NSLog("[%@] %@", tag, message)
        throwable?.let { NSLog("[%@] %@", tag, it.stackTraceToString()) }
    }

    actual fun e(tag: String, message: String, throwable: Throwable?) {
        NSLog("[%@] %@", tag, message)
        throwable?.let { NSLog("[%@] %@", tag, it.stackTraceToString()) }
    }
}
