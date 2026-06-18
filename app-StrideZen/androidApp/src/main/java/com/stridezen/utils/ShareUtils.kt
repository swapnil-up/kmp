package com.stridezen.utils

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

object ShareUtils {
    fun shareGpxFile(context: Context, gpxContent: String) {
        try {
            val cacheDir = File(context.cacheDir, "gpx_exports")
            cacheDir.mkdirs()

            val gpxFile = File(cacheDir, "StrideZen_Activity_${System.currentTimeMillis()}.gpx")
            gpxFile.writeText(gpxContent)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                gpxFile
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/gpx+xml"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "StrideZen Mindful Run")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(Intent.createChooser(intent, "Export Workout via\u2026"))
        } catch (_: Exception) {
            /* silently fall through */
        }
    }
}
