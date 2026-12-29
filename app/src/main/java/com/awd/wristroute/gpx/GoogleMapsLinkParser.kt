package com.awd.wristroute.gpx

object GoogleMapsLinkParser {

    private val rawCoordRegex = Regex(
        """^\s*(-?\d{1,2}\.\d+)\s*,\s*(-?\d{1,3}\.\d+)\s*$"""
    )

    private val shortUrlRegex = Regex(
        """(https?://(?:maps\.app\.goo\.gl|goo\.gl/maps)/[^\s]+)"""
    )

    private val urlRegex = Regex("""https?://[^\s]+""")

    // Google Maps URL patterns
    private val dirCoordsRegex = Regex(
        """/maps/dir/(-?\d{1,2}\.\d+),(-?\d{1,3}\.\d+)/(-?\d{1,2}\.\d+),(-?\d{1,3}\.\d+)"""
    )
    private val bang3d4dRegex = Regex(
        """!3d(-?\d{1,2}\.\d+)!4d(-?\d{1,3}\.\d+)"""
    )
    private val atCoordRegex = Regex(
        """@(-?\d{1,2}\.\d+),(-?\d{1,3}\.\d+)"""
    )
    private val queryCoordRegex = Regex(
        """[?&](?:q|ll|destination|daddr|origin|saddr)=(-?\d{1,2}\.\d+)(?:,|%2C)(-?\d{1,3}\.\d+)""",
        RegexOption.IGNORE_CASE
    )
    private val queryTextRegex = Regex(
        """[?&](?:q|destination|query)=([^&\s]+)""",
        RegexOption.IGNORE_CASE
    )

    fun parse(input: String): ParsedMapInput {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ParsedMapInput.Empty

        // 1. Direct "lat, lon"
        rawCoordRegex.find(trimmed)?.let { match ->
            val lat = match.groupValues[1].toDoubleOrNull()
            val lon = match.groupValues[2].toDoubleOrNull()
            if (isValidLatLon(lat, lon)) {
                return ParsedMapInput.Coordinates(GeoPoint(lat!!, lon!!))
            }
        }

        // 2. Short link that needs HTTP redirect expansion
        shortUrlRegex.find(trimmed)?.let { match ->
            return ParsedMapInput.ShortLink(match.groupValues[1])
        }

        // 3. Full Google Maps URL embedded inside shared text
        val url = urlRegex.find(trimmed)?.value
        if (url != null) {
            parseUrl(url)?.let { return it }
        }

        // 4. Plain text place query
        return ParsedMapInput.QueryText(trimmed)
    }

    fun parseUrl(url: String): ParsedMapInput? {
        // Prefer directions origin+destination pair
        dirCoordsRegex.find(url)?.let { match ->
            val lat1 = match.groupValues[1].toDoubleOrNull()
            val lon1 = match.groupValues[2].toDoubleOrNull()
            val lat2 = match.groupValues[3].toDoubleOrNull()
            val lon2 = match.groupValues[4].toDoubleOrNull()
            if (isValidLatLon(lat1, lon1) && isValidLatLon(lat2, lon2)) {
                return ParsedMapInput.DirectionsPair(
                    origin = GeoPoint(lat1!!, lon1!!),
                    destination = GeoPoint(lat2!!, lon2!!)
                )
            }
        }

        // !3dLAT!4dLON gives the exact pin location (more accurate than @viewport center)
        bang3d4dRegex.findAll(url).lastOrNull()?.let { match ->
            val lat = match.groupValues[1].toDoubleOrNull()
            val lon = match.groupValues[2].toDoubleOrNull()
            if (isValidLatLon(lat, lon)) {
                return ParsedMapInput.Coordinates(GeoPoint(lat!!, lon!!))
            }
        }

        queryCoordRegex.find(url)?.let { match ->
            val lat = match.groupValues[1].toDoubleOrNull()
            val lon = match.groupValues[2].toDoubleOrNull()
            if (isValidLatLon(lat, lon)) {
                return ParsedMapInput.Coordinates(GeoPoint(lat!!, lon!!))
            }
        }

        atCoordRegex.find(url)?.let { match ->
            val lat = match.groupValues[1].toDoubleOrNull()
            val lon = match.groupValues[2].toDoubleOrNull()
            if (isValidLatLon(lat, lon)) {
                return ParsedMapInput.Coordinates(GeoPoint(lat!!, lon!!))
            }
        }

        queryTextRegex.find(url)?.let { match ->
            val decoded = runCatching {
                java.net.URLDecoder.decode(match.groupValues[1], "UTF-8")
            }.getOrDefault(match.groupValues[1]).replace('+', ' ').trim()
            if (decoded.isNotEmpty()) {
                return ParsedMapInput.QueryText(decoded)
            }
        }

        return null
    }

    private fun isValidLatLon(lat: Double?, lon: Double?): Boolean {
        return lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0
    }
}
