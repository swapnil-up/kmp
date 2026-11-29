package com.kmp.platform

import platform.Foundation.NSOperationQueue
import platform.Foundation.NSThread
import platform.Foundation.NSURL
import platform.UIKit.UIApplication

/**
 * Opens a URL in the browser.
 *
 * `UIApplication.sharedApplication.openURL` is the way to hand a link to
 * Safari. It must be called on the main thread, because UIKit is not
 * thread-safe, so the call is hopped over.
 */
actual fun openUrl(url: String) {
    if (!isWebUrl(url)) {
        Log.w(TAG, "Refusing to open $url: only http and https links are opened")
        return
    }

    val nsUrl = NSURL.URLWithString(url) ?: run {
        Log.w(TAG, "Cannot open $url: it is not a usable URL")
        return
    }

    dispatchOnMain {
        val application = UIApplication.sharedApplication
        if (!application.canOpenURL(nsUrl)) {
            Log.w(TAG, "Cannot open $url: no app can handle it")
            return@dispatchOnMain
        }
        // `openURL` reports whether the URL was actually opened. It can
        // fail even when `canOpenURL` said yes — Safari may be restricted
        // by a screen-time setting, for instance.
        if (!application.openURL(nsUrl)) {
            Log.w(TAG, "Could not open $url")
        }
    }
}

/**
 * Runs [block] on the main thread.
 *
 * UIKit calls have to happen there. The main thread is the one the app's
 * UI runs on, so when the app is already in the foreground the work is
 * done straight away rather than waiting for the next frame.
 */
private fun dispatchOnMain(block: () -> Unit) {
    if (NSThread.isMainThread) {
        block()
        return
    }
    NSOperationQueue.mainQueue.addOperationWithBlock { block() }
}

private const val TAG = "LinkOpener"
