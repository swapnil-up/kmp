package com.kmp.modelstore

import com.kmp.preferences.Preferences
import com.kmp.preferences.createPreferences
import com.kmp.platform.currentTimeMillis
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask

/**
 * Creates a [ModelStore] backed by the app's Documents directory.
 *
 * This is the entry point for iOS apps.
 *
 * @param preferences Where the registry is kept. A default is created when
 *   this is not supplied, which is what most apps want.
 */
fun createModelStore(preferences: Preferences = createPreferences("model_store")): ModelStore =
    DefaultModelStore(
        fileSystem = IosModelFileSystem(documentsDirectory = documentsDirectory()),
        transport = IosTransport(),
        registry = PreferencesModelRegistry(preferences),
        now = { currentTimeMillis() },
    )

/**
 * The app's Documents directory.
 */
private fun documentsDirectory(): String {
    val urls = NSFileManager.defaultManager.URLsForDirectory(
        NSDocumentDirectory,
        inDomains = NSUserDomainMask,
    )
    return (urls.firstOrNull() as? NSURL)?.path
        ?: error("The app has no Documents directory")
}
