package com.stridezen.analytics

data class GpxPoint(
    val timestampMs: Long,
    val lat: Double,
    val lon: Double,
    val alt: Double,
    val cadence: Int
)

object GpxExporter {

    fun build(points: List<GpxPoint>): String {
        val xml = StringBuilder()
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        xml.append("<gpx version=\"1.1\" creator=\"StrideZen\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n")
        xml.append("  <trk>\n")
        xml.append("    <name>StrideZen Mindful Run</name>\n")
        xml.append("    <trkseg>\n")

        for (pt in points) {
            val timeStr = epochToIso8601(pt.timestampMs)
            xml.append("      <trkpt lat=\"${pt.lat}\" lon=\"${pt.lon}\">\n")
            xml.append("        <ele>${pt.alt}</ele>\n")
            xml.append("        <time>$timeStr</time>\n")
            xml.append("        <extensions>\n")
            xml.append("          <cadence>${pt.cadence}</cadence>\n")
            xml.append("        </extensions>\n")
            xml.append("      </trkpt>\n")
        }

        xml.append("    </trkseg>\n")
        xml.append("  </trk>\n")
        xml.append("</gpx>")
        return xml.toString()
    }
}

internal fun epochToIso8601(epochMs: Long): String {
    val totalSecs = epochMs / 1000
    val z = totalSecs / 86400 + 719468
    val era = (if (z >= 0) z else z - 146096) / 146097
    val doe = z - era * 146097
    val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
    val y = yoe + era * 400
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val d = doy - (153 * mp + 2) / 5 + 1
    val m = if (mp < 10) mp + 3 else mp - 9
    val year = y + if (m <= 2) 1 else 0

    val timeOfDay = (totalSecs % 86400).toInt()
    val h = timeOfDay / 3600
    val min = (timeOfDay % 3600) / 60
    val sec = timeOfDay % 60

    return "${pad(year.toInt(), 4)}-${pad(m.toInt(), 2)}-${pad(d.toInt(), 2)}T${pad(h, 2)}:${pad(min, 2)}:${pad(sec, 2)}Z"
}

private fun pad(n: Int, len: Int): String {
    val s = n.toString()
    return if (s.length >= len) s else "0".repeat(len - s.length) + s
}
