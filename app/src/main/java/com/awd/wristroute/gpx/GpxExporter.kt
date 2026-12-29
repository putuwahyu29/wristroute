package com.awd.wristroute.gpx

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object GpxExporter {

    fun toGpxXml(route: GpxRoute): String {
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val timestamp = isoFormat.format(Date(route.createdAtMillis))
        val safeName = escapeXml(route.name)
        val startName = escapeXml(route.start.label ?: "Titik Awal")
        val endName = escapeXml(route.end.label ?: "Tujuan")

        val sb = StringBuilder(route.trackPoints.size * 64 + 512)
        sb.append("""<?xml version="1.0" encoding="UTF-8"?>""").append('\n')
        sb.append(
            """<gpx version="1.1" creator="WristRoute" xmlns="http://www.topografix.com/GPX/1/1">"""
        ).append('\n')
        sb.append("  <metadata>\n")
        sb.append("    <name>").append(safeName).append("</name>\n")
        sb.append("    <time>").append(timestamp).append("</time>\n")
        sb.append("  </metadata>\n")

        sb.append(
            String.format(
                Locale.US,
                "  <wpt lat=\"%.6f\" lon=\"%.6f\"><name>%s</name></wpt>\n",
                route.start.latitude,
                route.start.longitude,
                startName
            )
        )
        sb.append(
            String.format(
                Locale.US,
                "  <wpt lat=\"%.6f\" lon=\"%.6f\"><name>%s</name></wpt>\n",
                route.end.latitude,
                route.end.longitude,
                endName
            )
        )

        sb.append("  <trk>\n")
        sb.append("    <name>").append(safeName).append("</name>\n")
        sb.append("    <trkseg>\n")
        route.trackPoints.forEach { pt ->
            sb.append(
                String.format(
                    Locale.US,
                    "      <trkpt lat=\"%.6f\" lon=\"%.6f\"><ele>0</ele></trkpt>\n",
                    pt.latitude,
                    pt.longitude
                )
            )
        }
        sb.append("    </trkseg>\n")
        sb.append("  </trk>\n")
        sb.append("</gpx>\n")
        return sb.toString()
    }

    fun suggestedFileName(routeName: String): String {
        val slug = routeName.lowercase(Locale.ROOT)
            .replace(Regex("""[^a-z0-9]+"""), "-")
            .trim('-')
            .take(40)
            .ifEmpty { "rute-wristroute" }
        return "$slug.gpx"
    }

    private fun escapeXml(input: String): String {
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
