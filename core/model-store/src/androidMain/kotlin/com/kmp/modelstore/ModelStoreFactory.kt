package com.kmp.modelstore

import android.content.Context
import android.os.StatFs
import com.kmp.preferences.Preferences
import com.kmp.preferences.createPreferences
import com.kmp.platform.currentTimeMillis

/**
 * Creates a [ModelStore] backed by the app's private storage.
 *
 * This is the entry point for Android apps. The store keeps its files under
 * the app's private files directory and its bookkeeping in preferences.
 *
 * @param context Any context; the application context is used internally.
 * @param preferences Where the registry is kept. A default is created when
 *   this is not supplied, which is what most apps want.
 */
fun createModelStore(
    context: Context,
    preferences: Preferences = createPreferences("model_store"),
): ModelStore {
    val appContext = context.applicationContext

    return DefaultModelStore(
        fileSystem = AndroidModelFileSystem(
            filesDirectory = appContext.filesDir.absolutePath,
            availableSpaceBytes = { appContext.availableBytes() },
        ),
        transport = HttpTransport(),
        registry = PreferencesModelRegistry(preferences),
        now = { currentTimeMillis() },
    )
}

/**
 * The free space on the volume that holds the app's files.
 *
 * `StatFs` reports the space on the filesystem the given path lives on, not
 * on the whole device. That is the space that matters — a model is written
 * there, and a device can have several volumes.
 */
private fun Context.availableBytes(): Long {
    val stat = StatFs(filesDir.absolutePath)
    return stat.availableBlocksLong * stat.blockSizeLong
}
