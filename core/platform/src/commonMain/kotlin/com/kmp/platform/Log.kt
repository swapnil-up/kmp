package com.kmp.platform

/**
 * Minimal multiplatform logging facade.
 *
 * Shared code cannot call `android.util.Log` — it does not exist on iOS. This
 * is a thin `expect`/`actual` wrapper so common modules can log without
 * pulling in a platform-specific API.
 *
 * Platform-specific code should use the platform's own logging facility
 * directly (for example `android.util.Log` on Android); this exists for
 * shared code that needs a log line.
 */
expect object Log {
    fun d(tag: String, message: String)
    fun i(tag: String, message: String)
    fun w(tag: String, message: String, throwable: Throwable? = null)
    fun e(tag: String, message: String, throwable: Throwable? = null)
}
