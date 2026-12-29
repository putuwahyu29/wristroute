package com.awd.wristroute.parser

import com.awd.wristroute.model.NavigationInstruction
import com.awd.wristroute.model.TurnDirection
import kotlin.math.roundToInt

object MapsNotificationParser {

    const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

    private val distanceRegex = Regex(
        pattern = """(?i)(?<!\d)(\d+(?:[.,]\d+)?)\s*(km|m|ft|mi|mil)\b"""
    )

    private val roundaboutExitRegex = Regex(
        pattern = """(?i)(?:keluar\s*ke[-\s]*(\d+)|exit\s*(\d+)|(\d+)(?:st|nd|rd|th)\s*exit)"""
    )

    private val etaRegex = Regex(
        pattern = """(?i)(\d+\s*(?:j|jam|hr|hrs|h|mnt|min|mins)\b[^·\n]*|\d{1,2}[:.]\d{2})"""
    )

    // Phrases indicating non-turn noise notifications from Google Maps
    private val ignoredKeywords = listOf(
        "bagikan ulasan",
        "ulas tempat",
        "rate this place",
        "review your visit",
        "share a photo",
        "tambahkan foto",
        "populer di sekitar",
        "trending near you",
        "mencari sinyal gps",
        "searching for gps",
        "menunggu lokasi",
        "rerouting",
        "mengubah rute",
        "mengalihkan rute",
        "menghitung rute",
        "calculating route"
    )

    private val navigationHintKeywords = listOf(
        "belok",
        "lurus",
        "terus",
        "lanjutkan",
        "putar balik",
        "bundaran",
        "tetap di",
        "tetap kiri",
        "tetap kanan",
        "ambil jalur",
        "ambil jalan keluar",
        "jalan keluar",
        "gabung",
        "tiba",
        "tujuan",
        "arahkan ke",
        "menuju",
        "turn ",
        "slight ",
        "sharp ",
        "keep left",
        "keep right",
        "u-turn",
        "uturn",
        "roundabout",
        "merge",
        "continue",
        "straight",
        "head north",
        "head south",
        "head east",
        "head west",
        "arrive",
        "destination",
        "take exit",
        "exit "
    )

    private val streetPrefixCleanupRegex = Regex(
        pattern = """(?i)^(?:di\s+bundaran,?\s*|at\s+the\s+roundabout,?\s*)?""" +
            """(?:ambil\s+(?:jalan\s+)?keluar(?:\s+ke[-\s]*\d+)?\s*(?:ke|menuju|di)?\s*|""" +
            """take\s+(?:the\s+)?(?:\d+(?:st|nd|rd|th)\s+)?exit\s*(?:onto|toward|on)?\s*|""" +
            """belok\s+(?:tajam|sedikit|agak)?\s*(?:ke\s*)?(?:kiri|kanan)\s*(?:ke|menuju|di)?\s*|""" +
            """lakukan\s+putar\s+balik\s*(?:di|ke|menuju)?\s*|""" +
            """putar\s+balik\s*(?:di|ke|menuju)?\s*|""" +
            """make\s+a\s+u-?turn\s*(?:onto|toward|at)?\s*|""" +
            """tetap\s+(?:di\s+)?(?:jalur\s+)?(?:kiri|kanan)\s*(?:ke|menuju|di)?\s*|""" +
            """keep\s+(?:left|right)\s*(?:onto|toward|on|to)?\s*|""" +
            """ambil\s+(?:jalur\s+)?(?:kiri|kanan)\s*(?:ke|menuju|di)?\s*|""" +
            """terus\s+(?:lurus\s+)?(?:di|ke|menuju)?\s*|""" +
            """lanjutkan\s+(?:lurus\s+)?(?:di|ke|menuju)?\s*|""" +
            """bergabunglah\s+(?:di|ke|menuju)?\s*|""" +
            """gabung\s+(?:di|ke|menuju)?\s*|""" +
            """merge\s+(?:onto|toward|with)?\s*|""" +
            """(?:slight|sharp|bear|turn)\s+(?:left|right)\s*(?:onto|toward|on)?\s*|""" +
            """continue\s+(?:straight\s+)?(?:onto|on|toward)?\s*|""" +
            """head\s+(?:north|south|east|west|northeast|northwest|southeast|southwest)\s*(?:on|toward)?\s*|""" +
            """tujuan\s+(?:anda\s+)?(?:ada\s+)?di\s+(?:sebelah\s+)?(?:kiri|kanan)[.,\s]*|""" +
            """your\s+destination\s+is\s+on\s+the\s+(?:left|right)[.,\s]*|""" +
            """(?:tiba\s+di|arrive\s+at)\s+)"""
    )

    private val leadingPunctuationRegex = Regex("""^[\s·•\-–—:,]+|[\s·•\-–—:,]+$""")

    fun parse(
        title: String?,
        text: String?,
        bigText: String? = null,
        subText: String? = null,
        extraLines: List<String> = emptyList(),
        isOngoing: Boolean = true,
        timestampMillis: Long = System.currentTimeMillis(),
        fallbackDistanceMeters: Int? = null,
        fallbackDirection: TurnDirection? = null
    ): NavigationInstruction? {
        val cleanTitle = title?.trim().orEmpty()
        val cleanText = text?.trim().orEmpty()
        val cleanBigText = bigText?.trim().orEmpty()
        val cleanSubText = subText?.trim().orEmpty()

        val allChunks = buildList {
            if (cleanTitle.isNotEmpty()) add(cleanTitle)
            if (cleanBigText.isNotEmpty()) add(cleanBigText)
            if (cleanText.isNotEmpty()) add(cleanText)
            extraLines.map { it.trim() }.filter { it.isNotEmpty() }.forEach { add(it) }
        }.distinct()

        if (allChunks.isEmpty()) return null

        val combined = allChunks.joinToString("\n")
        val lowerCombined = combined.lowercase()

        // Ignore reviews, promos, or transient rerouting/GPS messages
        if (ignoredKeywords.any { lowerCombined.contains(it) } &&
            navigationHintKeywords.none { lowerCombined.contains(it) }
        ) {
            return null
        }

        val hasDistance = distanceRegex.containsMatchIn(combined) || (fallbackDistanceMeters != null && fallbackDistanceMeters > 0)
        val hasNavKeyword = navigationHintKeywords.any { lowerCombined.contains(it) }

        // Require at least navigation wording, icon-detected turn, or ongoing notification with distance
        if (!hasNavKeyword && fallbackDirection == null && !(isOngoing && hasDistance)) {
            return null
        }

        // Guard against pure trip summary like "15 mnt (4,8 km) · Rute tercepat" without turn cue
        if (!hasNavKeyword && fallbackDirection == null && lowerCombined.contains("mnt") && !cleanTitle.contains(" m") &&
            !cleanText.contains("Jl.") && !cleanText.contains("St")
        ) {
            return null
        }

        val distanceMatch = distanceRegex.find(cleanTitle)
            ?: distanceRegex.find(cleanBigText)
            ?: distanceRegex.find(cleanText)
            ?: distanceRegex.find(combined)

        val distanceMeters = distanceMatch?.let { toMeters(it.groupValues[1], it.groupValues[2]) }
            ?: fallbackDistanceMeters?.takeIf { it > 0 }
        val distanceText = distanceMatch?.let { normalizeDistanceText(it.groupValues[1], it.groupValues[2]) }
            ?: fallbackDistanceMeters?.takeIf { it > 0 }?.let { formatMeters(it) }

        val textHasExplicitTurn = hasExplicitDirection(lowerCombined)
        val direction = when {
            textHasExplicitTurn -> detectDirection(lowerCombined)
            fallbackDirection != null -> fallbackDirection
            else -> detectDirection(lowerCombined)
        }
        val roundaboutExit = if (direction == TurnDirection.ROUNDABOUT) {
            extractRoundaboutExit(lowerCombined)
        } else {
            null
        }

        val streetName = extractStreetName(
            title = cleanTitle,
            primaryBody = cleanBigText.ifEmpty { cleanText },
            fallbackLines = allChunks,
            distanceMatchRaw = distanceMatch?.value
        )

        val etaText = extractEta(cleanSubText, allChunks)

        return NavigationInstruction(
            direction = direction,
            distanceText = distanceText,
            distanceMeters = distanceMeters,
            streetName = streetName,
            etaText = etaText,
            roundaboutExit = roundaboutExit,
            rawTitle = cleanTitle,
            rawText = cleanBigText.ifEmpty { cleanText },
            rawSubText = cleanSubText,
            timestampMillis = timestampMillis
        )
    }

    internal fun hasExplicitDirection(lowerText: String): Boolean {
        val cues = listOf(
            "tiba di", "anda telah tiba", "sampai di tujuan", "tujuan anda ada di",
            "arrive at", "arrived at", "your destination is on",
            "bundaran", "roundabout",
            "putar balik", "u-turn", "uturn",
            "tajam ke kiri", "tajam kiri", "sharp left",
            "tajam ke kanan", "tajam kanan", "sharp right",
            "sedikit ke kiri", "agak ke kiri", "serong kiri", "slight left", "bear left",
            "sedikit ke kanan", "agak ke kanan", "serong kanan", "slight right", "bear right",
            "tetap di jalur kiri", "tetap kiri", "ambil jalur kiri", "ambil kiri", "keep left",
            "tetap di jalur kanan", "tetap kanan", "ambil jalur kanan", "ambil kanan", "keep right",
            "gabung", "bergabunglah", "merge",
            "belok kiri", "ke kiri", "turn left", "left onto", "left toward",
            "belok kanan", "ke kanan", "turn right", "right onto", "right toward",
            "lurus", "terus", "lanjutkan", "straight", "continue", "head "
        )
        return cues.any { lowerText.contains(it) }
    }

    private fun formatMeters(meters: Int): String {
        return if (meters >= 1000) {
            val km = meters / 1000.0
            String.format(java.util.Locale.US, "%.1f km", km).replace('.', ',')
        } else {
            "$meters m"
        }
    }

    internal fun detectDirection(lowerText: String): TurnDirection {
        // Check arrive first when explicitly arriving
        if (lowerText.contains("tiba di") ||
            lowerText.contains("anda telah tiba") ||
            lowerText.contains("sampai di tujuan") ||
            lowerText.contains("tujuan anda ada di") ||
            lowerText.contains("arrive at") ||
            lowerText.contains("arrived at") ||
            lowerText.contains("your destination is on")
        ) {
            return TurnDirection.ARRIVE
        }

        // Roundabout
        if (lowerText.contains("bundaran") || lowerText.contains("roundabout")) {
            return TurnDirection.ROUNDABOUT
        }

        // U-turn
        if (lowerText.contains("putar balik") ||
            lowerText.contains("u-turn") ||
            lowerText.contains("uturn")
        ) {
            return if (lowerText.contains("kanan") || lowerText.contains("right")) {
                TurnDirection.U_TURN_RIGHT
            } else {
                TurnDirection.U_TURN_LEFT
            }
        }

        // Sharp turns
        if (lowerText.contains("tajam ke kiri") ||
            lowerText.contains("tajam kiri") ||
            lowerText.contains("sharp left")
        ) {
            return TurnDirection.SHARP_LEFT
        }
        if (lowerText.contains("tajam ke kanan") ||
            lowerText.contains("tajam kanan") ||
            lowerText.contains("sharp right")
        ) {
            return TurnDirection.SHARP_RIGHT
        }

        // Slight turns
        if (lowerText.contains("sedikit ke kiri") ||
            lowerText.contains("agak ke kiri") ||
            lowerText.contains("serong kiri") ||
            lowerText.contains("slight left") ||
            lowerText.contains("bear left")
        ) {
            return TurnDirection.SLIGHT_LEFT
        }
        if (lowerText.contains("sedikit ke kanan") ||
            lowerText.contains("agak ke kanan") ||
            lowerText.contains("serong kanan") ||
            lowerText.contains("slight right") ||
            lowerText.contains("bear right")
        ) {
            return TurnDirection.SLIGHT_RIGHT
        }

        // Keep lane / fork
        if (lowerText.contains("tetap di jalur kiri") ||
            lowerText.contains("tetap kiri") ||
            lowerText.contains("ambil jalur kiri") ||
            lowerText.contains("ambil kiri") ||
            lowerText.contains("keep left")
        ) {
            return TurnDirection.KEEP_LEFT
        }
        if (lowerText.contains("tetap di jalur kanan") ||
            lowerText.contains("tetap kanan") ||
            lowerText.contains("ambil jalur kanan") ||
            lowerText.contains("ambil kanan") ||
            lowerText.contains("keep right")
        ) {
            return TurnDirection.KEEP_RIGHT
        }

        // Merge
        if (lowerText.contains("gabung") ||
            lowerText.contains("bergabunglah") ||
            lowerText.contains("merge")
        ) {
            return TurnDirection.MERGE
        }

        // Standard left / right (avoid matching "sebelah kiri" which was handled in ARRIVE)
        if (lowerText.contains("belok kiri") ||
            lowerText.contains("ke kiri") ||
            lowerText.contains("turn left") ||
            lowerText.contains("left onto") ||
            lowerText.contains("left toward")
        ) {
            return TurnDirection.LEFT
        }
        if (lowerText.contains("belok kanan") ||
            lowerText.contains("ke kanan") ||
            lowerText.contains("turn right") ||
            lowerText.contains("right onto") ||
            lowerText.contains("right toward")
        ) {
            return TurnDirection.RIGHT
        }

        // Straight / continue / head
        if (lowerText.contains("lurus") ||
            lowerText.contains("terus") ||
            lowerText.contains("lanjutkan") ||
            lowerText.contains("straight") ||
            lowerText.contains("continue") ||
            lowerText.contains("head ")
        ) {
            return TurnDirection.STRAIGHT
        }

        return TurnDirection.STRAIGHT
    }

    private fun extractRoundaboutExit(lowerText: String): Int? {
        val match = roundaboutExitRegex.find(lowerText) ?: return null
        return match.groupValues.drop(1).firstOrNull { it.isNotEmpty() }?.toIntOrNull()
    }

    private fun normalizeDistanceText(rawNumber: String, rawUnit: String): String {
        val unit = rawUnit.lowercase()
        val displayUnit = when (unit) {
            "mil" -> "mi"
            else -> unit
        }
        val cleanNum = rawNumber.trim()
        return "$cleanNum $displayUnit"
    }

    private fun toMeters(rawNumber: String, rawUnit: String): Int? {
        val value = rawNumber.replace(',', '.').toDoubleOrNull() ?: return null
        val meters = when (rawUnit.lowercase()) {
            "km" -> value * 1000.0
            "m" -> value
            "ft" -> value * 0.3048
            "mi", "mil" -> value * 1609.344
            else -> return null
        }
        return meters.roundToInt()
    }

    private fun extractStreetName(
        title: String,
        primaryBody: String,
        fallbackLines: List<String>,
        distanceMatchRaw: String?
    ): String? {
        // Order candidates: body first (Google Maps usually puts instruction+street in text/bigText),
        // then title remainder after distance separator (e.g. "200 m · Jl. Jend. Sudirman")
        val candidates = mutableListOf<String>()
        if (primaryBody.isNotEmpty()) {
            primaryBody.lines().forEach { line -> candidates.add(line) }
        }
        if (title.isNotEmpty()) {
            val withoutDistance = if (distanceMatchRaw != null) {
                title.replace(distanceMatchRaw, "")
            } else {
                title
            }
            candidates.add(withoutDistance)
        }
        fallbackLines.forEach { line ->
            line.lines().forEach { candidates.add(it) }
        }

        for (raw in candidates) {
            // Split segments separated by middle dot if any carry ETA
            val mainPart = raw.split('·', '•')
                .map { it.trim() }
                .firstOrNull { part ->
                    part.isNotEmpty() &&
                        !isPureDistanceOrEta(part) &&
                        !isGenericDirectionOnly(part)
                } ?: continue

            var cleaned = mainPart
                .replace(streetPrefixCleanupRegex, "")
                .replace(leadingPunctuationRegex, "")
                .trim()

            // Run cleanup twice for chained phrases like "Di bundaran, ambil keluar ke-2 ke Jl. ..."
            val secondPass = cleaned
                .replace(streetPrefixCleanupRegex, "")
                .replace(leadingPunctuationRegex, "")
                .trim()
            if (secondPass.isNotEmpty()) {
                cleaned = secondPass
            }

            if (cleaned.length >= 2 &&
                !isPureDistanceOrEta(cleaned) &&
                !isGenericDirectionOnly(cleaned)
            ) {
                return cleaned
            }
        }
        return null
    }

    private fun isPureDistanceOrEta(segment: String): Boolean {
        val stripped = segment.trim()
        if (stripped.isEmpty()) return true
        val withoutDist = distanceRegex.replace(stripped, "")
            .replace(Regex("""(?i)\b\d+\s*(?:j|jam|hr|hrs|h|mnt|min|mins)\b"""), "")
            .replace(Regex("""\d{1,2}[:.]\d{2}"""), "")
            .replace(Regex("""[\s()·•\-–—:,]+"""), "")
        return withoutDist.isEmpty()
    }

    private fun isGenericDirectionOnly(segment: String): Boolean {
        val lower = segment.lowercase().trim()
        val exactNoise = setOf(
            "belok kiri", "belok kanan", "kiri", "kanan", "lurus", "terus lurus",
            "puter balik", "putar balik", "bundaran", "serong kiri", "serong kanan",
            "belok tajam kiri", "belok tajam kanan", "tetap kiri", "tetap kanan",
            "turn left", "turn right", "left", "right", "straight", "continue",
            "u-turn", "roundabout", "keep left", "keep right", "merge", "arrive",
            "rute tercepat", "fastest route", "navigasi aktif", "tiba di tujuan",
            "sekarang", "now"
        )
        return lower in exactNoise
    }

    private fun extractEta(subText: String, chunks: List<String>): String? {
        if (subText.isNotBlank() && etaRegex.containsMatchIn(subText)) {
            return subText.trim()
        }
        val etaLine = chunks.firstOrNull { chunk ->
            val lower = chunk.lowercase()
            (lower.contains("mnt") || lower.contains("min") || lower.contains("jam") || lower.contains("hr")) &&
                !navigationHintKeywords.any { lower.contains(it) }
        }
        return etaLine?.trim()
    }
}
