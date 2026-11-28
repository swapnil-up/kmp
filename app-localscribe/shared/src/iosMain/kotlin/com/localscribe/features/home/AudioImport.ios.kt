package com.localscribe.features.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.*
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTTypeAudio
import platform.UniformTypeIdentifiers.UTTypeMPEG4Audio
import platform.darwin.NSObject

/**
 * iOS implementation of the audio import launcher.
 *
 * Presents a `UIDocumentPickerViewController` restricted to audio content and
 * copies the picked file into the app's Documents directory so the recording
 * pipeline can read it by path, matching the Android behaviour.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberAudioImportLauncher(
    onFileImported: (String) -> Unit,
): () -> Unit {
    val holder = remember { DocumentPickerDelegate() }

    val launch: () -> Unit = {
        val picker = UIDocumentPickerViewController(
            forOpeningContentTypes = listOf(UTTypeMPEG4Audio, UTTypeAudio),
        )
        picker.delegate = holder

        holder.onPicked = picked@{ urls ->
            val url = urls.firstOrNull()
            if (url == null) return@picked
            val path = copyIntoDocuments(url, fallbackName = "imported.m4a")
            if (path != null) onFileImported(path)
        }

        val root = currentRootViewController()
        if (root != null) {
            root.presentViewController(picker, animated = true, completion = null)
        }
    }

    return launch
}

/**
 * Bridges `UIDocumentPickerDelegateProtocol` back to Kotlin.
 *
 * The protocol is not exposed as a Kotlin interface, so the implementation
 * subclasses `NSObject` and declares the protocol conformance.
 */
private class DocumentPickerDelegate : NSObject(), UIDocumentPickerDelegateProtocol {
    var onPicked: (List<NSURL>) -> Unit = {}

    override fun documentPicker(
        documentPicker: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>,
    ) {
        @Suppress("UNCHECKED_CAST")
        onPicked((didPickDocumentsAtURLs as List<NSURL>))
    }
}

/** Copies a picked file into Documents/recordings and returns its path. */
@OptIn(ExperimentalForeignApi::class)
private fun copyIntoDocuments(url: NSURL, fallbackName: String): String? {
    return try {
        val documents = NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = false,
            error = null,
        ) ?: return null

        val name = url.lastPathComponent?.takeIf { it.isNotBlank() } ?: fallbackName
        val recordings = documents.URLByAppendingPathComponent("recordings", isDirectory = true)
            ?: return null

        NSFileManager.defaultManager.createDirectoryAtURL(
            recordings,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )

        val destination = recordings.URLByAppendingPathComponent(name, isDirectory = false)
            ?: return null

        val existingPath = destination.path
        if (existingPath != null &&
            NSFileManager.defaultManager.fileExistsAtPath(existingPath)
        ) {
            NSFileManager.defaultManager.removeItemAtURL(destination, error = null)
        }

        val copied = NSFileManager.defaultManager.copyItemAtURL(
            url,
            destination,
            error = null,
        )
        if (copied) destination.path else null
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
