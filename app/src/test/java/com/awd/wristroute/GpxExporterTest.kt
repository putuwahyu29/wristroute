package com.awd.wristroute

import com.awd.wristroute.gpx.GeoPoint
import com.awd.wristroute.gpx.GpxExporter
import com.awd.wristroute.gpx.GpxRoute
import com.awd.wristroute.gpx.RouteProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GpxExporterTest {

    @Test
    fun generatesValidEscapedGpx11Xml() {
        val route = GpxRoute(
            name = "Gowes Pagi <Monas & HI>",
            profile = RouteProfile.CYCLING,
            start = GeoPoint(-6.175392, 106.827153, "Monas"),
            end = GeoPoint(-6.194449, 106.822920, "Bundaran HI"),
            trackPoints = listOf(
                GeoPoint(-6.175392, 106.827153),
                GeoPoint(-6.185000, 106.825000),
                GeoPoint(-6.194449, 106.822920)
            ),
            distanceMeters = 2747.0,
            durationSeconds = 1080.0,
            turnSummaries = listOf("Mulai", "Tiba"),
            createdAtMillis = 1_700_000_000_000L
        )

        val xml = GpxExporter.toGpxXml(route)
        assertTrue(xml.startsWith("""<?xml version="1.0" encoding="UTF-8"?>"""))
        assertTrue(xml.contains("""<gpx version="1.1" creator="WristRoute""""))
        assertTrue(xml.contains("&lt;Monas &amp; HI&gt;"))
        assertTrue(xml.contains("""<trkpt lat="-6.175392" lon="106.827153">"""))
        assertTrue(xml.contains("""<trkpt lat="-6.194449" lon="106.822920">"""))
        assertTrue(xml.contains("""<wpt lat="-6.194449" lon="106.822920"><name>Bundaran HI</name></wpt>"""))
        assertTrue(xml.trimEnd().endsWith("</gpx>"))
    }

    @Test
    fun createsCleanGpxFileNameSlug() {
        assertEquals("monas-ke-bundaran-hi.gpx", GpxExporter.suggestedFileName("Monas ke Bundaran HI!"))
        assertEquals("rute-wristroute.gpx", GpxExporter.suggestedFileName("   "))
    }
}
