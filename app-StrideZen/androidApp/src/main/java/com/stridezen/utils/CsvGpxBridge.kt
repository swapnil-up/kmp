package com.stridezen.utils

import com.stridezen.analytics.GpxPoint
import java.io.File

object CsvGpxBridge {
    fun parseCsvToGpxPoints(csvFile: File): List<GpxPoint> {
        if (!csvFile.exists()) return emptyList()

        val points = mutableListOf<GpxPoint>()
        csvFile.useLines { lines ->
            lines.drop(1).forEach { line ->
                val tokens = line.split(",")
                if (tokens.size >= 5) {
                    try {
                        points.add(
                            GpxPoint(
                                timestampMs = tokens[0].toLong(),
                                lat = tokens[1].toDouble(),
                                lon = tokens[2].toDouble(),
                                alt = tokens[3].toDouble(),
                                cadence = tokens[4].toFloat().toInt()
                            )
                        )
                    } catch (_: NumberFormatException) {
                        /* skip malformed row */
                    }
                }
            }
        }
        return points
    }
}
