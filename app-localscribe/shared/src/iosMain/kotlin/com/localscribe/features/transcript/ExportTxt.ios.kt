package com.localscribe.features.transcript

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.*
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerMode
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.darwin.NSObject

/**
 * iOS implementation of the transcript export launcher.
 *
 * Writes the transcript to a scratch file and presents a
 * `UIDocumentPickerViewController` in export mode so the user can choose where
 * to save it.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberExportTxtLauncher(
    content: String,
    filename: String,
): () -> Unit {
    val holder = remember { ExportPickerDelegate() }
    val currentContent = rememberUpdatedState(content)

    val launch: () -> Unit = {
        val url = writeScratchFile(currentContent.value, filename)
        if (url != null) {
            val picker = UIDocumentPickerViewController(
                uRLs = listOf(url),
                inMode = UIDocumentPickerMode.UIDocumentPickerModeExportToService,
            )
            picker.delegate = holder
            holder.onPicked = { }

            val root = currentRootViewController()
            if (root != null) {
                root.presentViewController(picker, animated = true, completion = null)
            }
        }
    }

    return launch
}

/** Bridges `UIDocumentPickerDelegateProtocol` back to Kotlin. */
private class ExportPickerDelegate : NSObject(), UIDocumentPickerDelegateProtocol {
    var onPicked: (List<NSURL>) -> Unit = {}

    override fun documentPicker(
        documentPicker: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>,
    ) {
        @Suppress("UNCHECKED_CAST")
        onPicked((didPickDocumentsAtURLs as List<NSURL>))
    }
}

/** Writes the content to a scratch file and returns its URL. */
@OptIn(ExperimentalForeignApi::class)
private fun writeScratchFile(content: String, filename: String): NSURL? {
    return try {
        val directory = NSFileManager.defaultManager.URLForDirectory(
            directory = NSCachesDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        ) ?: return null

        val safeName = filename.ifBlank { "transcript.txt" }
        val url = directory.URLByAppendingPathComponent(safeName, isDirectory = false)
            ?: return null

        // `dataUsingEncoding` is an extension on `NSString`, so the Kotlin
        // string has to be bridged first.
        val text = NSString.create(string = content)
        val data: NSData = text.dataUsingEncoding(NSUTF8StringEncoding) ?: return null
        data.writeToURL(url, atomically = true)
        url
    } catch (_: Exception) {
        null
    }
}

/** Finds the view controller currently on screen, to present the picker from. */
@OptIn(ExperimentalForeignApi::class)
private fun currentRootViewController(): UIViewController? {
    val window = UIApplication.sharedApplication.keyWindow ?: return null
    var controller = window.rootViewController
    while (controller?.presentedViewController != null) {
        controller = controller.presentedViewController
    }
    return controller
}
