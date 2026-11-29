package com.kmp.platform

import android.content.Intent
import android.net.Uri
import android.util.Log

/**
 * Opens a URL in the browser.
 *
 * The intent is started with `FLAG_ACTIVITY_NEW_TASK` because the app may
 * not be in the foreground when the link is opened, and an intent started
 * from a non-activity context needs it.
 */
actual fun openUrl(url: String) {
    val context = AndroidContext.appContext ?: run {
        Log.w(TAG, "Cannot open $url: the Android context is not initialised")
        return
    }

    if (!isWebUrl(url)) {
        Log.w(TAG, "Refusing to open $url: only http and https links are opened")
        return
    }

    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    // A device with no browser installed throws rather than doing nothing,
    // and there is nothing useful the app can do about it.
    runCatching { context.startActivity(intent) }
        .onFailure { Log.w(TAG, "Could not open $url", it) }
}

/**
 * The tag used for the log messages.
 */
private const val TAG = "LinkOpener"
