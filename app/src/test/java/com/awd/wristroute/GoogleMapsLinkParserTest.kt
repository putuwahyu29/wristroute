package com.awd.wristroute

import com.awd.wristroute.gpx.GoogleMapsLinkParser
import com.awd.wristroute.gpx.ParsedMapInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleMapsLinkParserTest {

    @Test
    fun parsesRawLatLonCoordinates() {
        val parsed = GoogleMapsLinkParser.parse("-6.175392, 106.827153")
        assertTrue(parsed is ParsedMapInput.Coordinates)
        val pt = (parsed as ParsedMapInput.Coordinates).point
        assertEquals(-6.175392, pt.latitude, 1e-6)
        assertEquals(106.827153, pt.longitude, 1e-6)
    }

    @Test
    fun parsesDirectionsPairUrl() {
        val url = "https://www.google.com/maps/dir/-6.175392,106.827153/-6.194449,106.822920"
        val parsed = GoogleMapsLinkParser.parse(url)
        assertTrue(parsed is ParsedMapInput.DirectionsPair)
        val pair = parsed as ParsedMapInput.DirectionsPair
        assertEquals(-6.175392, pair.origin.latitude, 1e-6)
        assertEquals(106.822920, pair.destination.longitude, 1e-6)
    }

    @Test
    fun prefersBang3d4dOverViewportCenter() {
        val url = "https://www.google.com/maps/place/Monas/@-6.170000,106.820000,15z/data=!3d-6.175392!4d106.827153"
        val parsed = GoogleMapsLinkParser.parse(url)
        assertTrue(parsed is ParsedMapInput.Coordinates)
        val pt = (parsed as ParsedMapInput.Coordinates).point
        assertEquals(-6.175392, pt.latitude, 1e-6)
        assertEquals(106.827153, pt.longitude, 1e-6)
    }

    @Test
    fun detectsShortGoogleMapsLinkInsideSharedText() {
        val shared = "Lihat lokasi ini di Google Maps: https://maps.app.goo.gl/abcDEF123"
        val parsed = GoogleMapsLinkParser.parse(shared)
        assertTrue(parsed is ParsedMapInput.ShortLink)
        assertEquals("https://maps.app.goo.gl/abcDEF123", (parsed as ParsedMapInput.ShortLink).url)
    }

    @Test
    fun parsesPlainTextAsQuery() {
        val parsed = GoogleMapsLinkParser.parse("Monas Jakarta")
        assertTrue(parsed is ParsedMapInput.QueryText)
        assertEquals("Monas Jakarta", (parsed as ParsedMapInput.QueryText).query)
    }
}
