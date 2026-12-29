package com.awd.wristroute.parser

import com.awd.wristroute.model.AppSettings
import com.awd.wristroute.model.ArrowStyle
import com.awd.wristroute.model.FormattedBandNotification
import com.awd.wristroute.model.NavigationInstruction
import com.awd.wristroute.model.TurnDirection
import java.util.Locale

object TurnArrowRenderer {

    /**
     * Hangul Filler (U+3164) is non-whitespace (won't be stripped by watch/companion trim())
     * and matches the exact 1:1 advance width of '■' on Huawei Band/Watch fonts.
     */
    const val DEFAULT_SPACER: String = "\u3164"

    /**
     * 5x5 geometric block matrices using crisp Unicode glyphs (■, ◢, ◣, ◤, ◥, ▼).
     * '.' marks an empty cell replaced by [DEFAULT_SPACER].
     */
    private val geometricMatrices: Map<TurnDirection, List<String>> = mapOf(
        TurnDirection.STRAIGHT to listOf(
            ".◢◣.",
            "◢■■◣",
            ".■■.",
            ".■■.",
            ".■■."
        ),
        TurnDirection.LEFT to listOf(
            ".◢...",
            "◢■■■◣",
            "◥■..■",
            ".◥..■",
            "....■"
        ),
        TurnDirection.RIGHT to listOf(
            "...◣.",
            "◢■■■◣",
            "■..■◤",
            "■..◤.",
            "■...."
        ),
        TurnDirection.SLIGHT_LEFT to listOf(
            "■■■..",
            "■■◣..",
            "■.■◣.",
            "...■◣",
            "....■"
        ),
        TurnDirection.SLIGHT_RIGHT to listOf(
            "..■■■",
            "..◢■■",
            ".◢■.■",
            "◢■...",
            "■...."
        ),
        TurnDirection.KEEP_LEFT to listOf(
            "◢■◣..",
            "■■■..",
            "..■◣.",
            "...■.",
            "...■."
        ),
        TurnDirection.KEEP_RIGHT to listOf(
            "..◢■◣",
            "..■■■",
            ".◢■..",
            ".■...",
            ".■..."
        ),
        TurnDirection.SHARP_LEFT to listOf(
            "....■",
            "...■◤",
            "■.■◤.",
            "■■■..",
            "■■■◤."
        ),
        TurnDirection.SHARP_RIGHT to listOf(
            "■....",
            "◥■...",
            ".◥■.■",
            "..■■■",
            ".◥■■■"
        ),
        TurnDirection.U_TURN_LEFT to listOf(
            ".◢■■◣",
            ".■..■",
            ".■..■",
            "■■■.■",
            "◥■◤.■"
        ),
        TurnDirection.U_TURN_RIGHT to listOf(
            "◢■■◣.",
            "■..■.",
            "■..■.",
            "■.■■■",
            "■.◥■◤"
        ),
        TurnDirection.ROUNDABOUT to listOf(
            ".◢■◣.",
            "◢◤.◥◣",
            "■...■",
            "◥◣.◢◤",
            ".◥■◤."
        ),
        TurnDirection.MERGE to listOf(
            ".◢◣.",
            "◢■■◣",
            ".■■.",
            "◢..◣",
            "■..■"
        ),
        TurnDirection.ARRIVE to listOf(
            ".◢■◣.",
            "◢◤.◥◣",
            "◥◣.◢◤",
            ".◥■◤.",
            "..▼.."
        )
    )

    private val solidPixelMatrices: Map<TurnDirection, List<String>> = mapOf(
        TurnDirection.STRAIGHT to listOf(
            ".■■.",
            "■■■■",
            ".■■.",
            ".■■.",
            ".■■."
        ),
        TurnDirection.LEFT to listOf(
            ".■...",
            "■■■■■",
            "■■..■",
            ".■..■",
            "....■"
        ),
        TurnDirection.RIGHT to listOf(
            "...■.",
            "■■■■■",
            "■..■■",
            "■..■.",
            "■...."
        ),
        TurnDirection.SLIGHT_LEFT to listOf(
            "■■■..",
            "■■...",
            "■.■..",
            "...■.",
            "....■"
        ),
        TurnDirection.SLIGHT_RIGHT to listOf(
            "..■■■",
            "...■■",
            "..■.■",
            ".■...",
            "■...."
        ),
        TurnDirection.KEEP_LEFT to listOf(
            "■■...",
            "■■■..",
            "..■..",
            "...■.",
            "...■."
        ),
        TurnDirection.KEEP_RIGHT to listOf(
            "...■■",
            "..■■■",
            "..■..",
            ".■...",
            ".■..."
        ),
        TurnDirection.SHARP_LEFT to listOf(
            "....■",
            "...■.",
            "■.■..",
            "■■...",
            "■■■.."
        ),
        TurnDirection.SHARP_RIGHT to listOf(
            "■....",
            ".■...",
            "..■.■",
            "...■■",
            "..■■■"
        ),
        TurnDirection.U_TURN_LEFT to listOf(
            ".■■■■",
            ".■..■",
            ".■..■",
            "■■■.■",
            ".■..■"
        ),
        TurnDirection.U_TURN_RIGHT to listOf(
            "■■■■.",
            "■..■.",
            "■..■.",
            "■.■■■",
            "■..■."
        ),
        TurnDirection.ROUNDABOUT to listOf(
            ".■■■.",
            "■...■",
            "■...■",
            "■...■",
            ".■■■."
        ),
        TurnDirection.MERGE to listOf(
            "..■..",
            ".■■■.",
            "..■..",
            ".■.■.",
            "■...■"
        ),
        TurnDirection.ARRIVE to listOf(
            ".■■■.",
            "■.■.■",
            "■...■",
            ".■■■.",
            "..■.."
        )
    )

    // Strictly non-emoji Unicode Geometric Shapes (U+25A0–U+25FF) so symbols stay
    // visible on lean firmware fonts like Huawei Band 10 as well as Watch GT 5.
    private val compactSymbols: Map<TurnDirection, String> = mapOf(
        TurnDirection.STRAIGHT to "▲",
        TurnDirection.LEFT to "◀",
        TurnDirection.RIGHT to "▶",
        TurnDirection.SLIGHT_LEFT to "◤",
        TurnDirection.SLIGHT_RIGHT to "◥",
        TurnDirection.SHARP_LEFT to "◀▼",
        TurnDirection.SHARP_RIGHT to "▼▶",
        TurnDirection.KEEP_LEFT to "◤▲",
        TurnDirection.KEEP_RIGHT to "▲◥",
        TurnDirection.U_TURN_LEFT to "▼▲",
        TurnDirection.U_TURN_RIGHT to "▲▼",
        TurnDirection.ROUNDABOUT to "○",
        TurnDirection.MERGE to "◤◥",
        TurnDirection.ARRIVE to "●"
    )

    // Standard Unicode directional arrows for Wear OS / Samsung / Garmin / Amazfit fonts.
    private val standardArrows: Map<TurnDirection, String> = mapOf(
        TurnDirection.STRAIGHT to "↑",
        TurnDirection.LEFT to "←",
        TurnDirection.RIGHT to "→",
        TurnDirection.SLIGHT_LEFT to "↖",
        TurnDirection.SLIGHT_RIGHT to "↗",
        TurnDirection.SHARP_LEFT to "↙",
        TurnDirection.SHARP_RIGHT to "↘",
        TurnDirection.KEEP_LEFT to "↖↑",
        TurnDirection.KEEP_RIGHT to "↑↗",
        TurnDirection.U_TURN_LEFT to "↺",
        TurnDirection.U_TURN_RIGHT to "↻",
        TurnDirection.ROUNDABOUT to "⟳",
        TurnDirection.MERGE to "↗↖",
        TurnDirection.ARRIVE to "◎"
    )

    // Pure ASCII arrows guaranteed to render on every smartwatch/band firmware.
    private val asciiArrows: Map<TurnDirection, String> = mapOf(
        TurnDirection.STRAIGHT to "^",
        TurnDirection.LEFT to "<-",
        TurnDirection.RIGHT to "->",
        TurnDirection.SLIGHT_LEFT to "<^",
        TurnDirection.SLIGHT_RIGHT to "^>",
        TurnDirection.SHARP_LEFT to "<<",
        TurnDirection.SHARP_RIGHT to ">>",
        TurnDirection.KEEP_LEFT to "<|",
        TurnDirection.KEEP_RIGHT to "|>",
        TurnDirection.U_TURN_LEFT to "<-U",
        TurnDirection.U_TURN_RIGHT to "U->",
        TurnDirection.ROUNDABOUT to "(O)",
        TurnDirection.MERGE to "><",
        TurnDirection.ARRIVE to "[X]"
    )

    fun rawMatrix(direction: TurnDirection, style: ArrowStyle): List<String> {
        return when (style) {
            ArrowStyle.GEOMETRIC_BLOCKS -> geometricMatrices.getValue(direction)
            ArrowStyle.SOLID_PIXEL, ArrowStyle.MONO_DOT_GRID -> solidPixelMatrices.getValue(direction)
            ArrowStyle.COMPACT_UNICODE -> listOf(compactSymbols.getValue(direction))
            ArrowStyle.STANDARD_ARROW -> listOf(standardArrows.getValue(direction))
            ArrowStyle.ASCII_SIMPLE -> listOf(asciiArrows.getValue(direction))
            ArrowStyle.TEXT_ONLY -> emptyList()
        }
    }

    fun renderArrow(
        direction: TurnDirection,
        style: ArrowStyle,
        spacer: String = DEFAULT_SPACER
    ): String {
        val rows = rawMatrix(direction, style)
        return when (style) {
            ArrowStyle.COMPACT_UNICODE, ArrowStyle.STANDARD_ARROW, ArrowStyle.ASCII_SIMPLE -> rows.first()
            ArrowStyle.MONO_DOT_GRID -> rows.joinToString("\n") { row ->
                row.replace("■", "●").replace(".", "\u3000")
            }
            ArrowStyle.TEXT_ONLY -> ""
            ArrowStyle.GEOMETRIC_BLOCKS, ArrowStyle.SOLID_PIXEL -> rows.joinToString("\n") { row ->
                row.replace(".", spacer)
            }
        }
    }

    fun format(
        instruction: NavigationInstruction,
        settings: AppSettings
    ): FormattedBandNotification {
        val profile = settings.screenProfile
        val directionLabel = if (profile == com.awd.wristroute.model.BandScreenProfile.WIDE) {
            instruction.direction.label(
                language = settings.labelLanguage,
                roundaboutExit = instruction.roundaboutExit
            ).uppercase(Locale.getDefault())
        } else {
            instruction.direction.watchLabel(
                language = settings.labelLanguage,
                roundaboutExit = instruction.roundaboutExit
            )
        }

        val maxTitle = profile.maxTitleChars
        val rawDist = instruction.distanceText?.trim().orEmpty()
        val title = when {
            rawDist.isEmpty() -> directionLabel.take(maxTitle)
            "$rawDist · $directionLabel".length <= maxTitle -> "$rawDist · $directionLabel"
            else -> {
                val compactDist = rawDist.replace(" ", "")
                val shortLabel = instruction.direction.watchLabel(
                    language = settings.labelLanguage,
                    roundaboutExit = instruction.roundaboutExit
                )
                when {
                    "$compactDist · $shortLabel".length <= maxTitle -> "$compactDist · $shortLabel"
                    "$compactDist·$shortLabel".length <= maxTitle -> "$compactDist·$shortLabel"
                    else -> "$compactDist·${shortLabel.replace(" ", "")}".take(maxTitle)
                }
            }
        }

        val arrowBlock = renderArrow(
            direction = instruction.direction,
            style = settings.arrowStyle,
            spacer = DEFAULT_SPACER
        )

        val streetLine = if (settings.showStreetName && !instruction.streetName.isNullOrBlank()) {
            cleanStreetForWatch(instruction.streetName, maxChars = profile.maxStreetChars)
        } else {
            null
        }

        val parts = mutableListOf<String>()
        if (arrowBlock.isNotEmpty()) {
            parts += arrowBlock
        }
        if (streetLine != null) {
            parts += streetLine
        }
        if (settings.showEta && !instruction.etaText.isNullOrBlank()) {
            parts += instruction.etaText.trim().take(if (profile == com.awd.wristroute.model.BandScreenProfile.COMPACT) 18 else 24)
        }

        return FormattedBandNotification(
            title = title,
            body = parts.joinToString("\n"),
            arrowBlock = arrowBlock,
            streetLine = streetLine
        )
    }

    private fun cleanStreetForWatch(raw: String, maxChars: Int = 34): String {
        val shortened = raw
            .substringBefore(",")
            .trim()
            .replace(Regex("""(?i)^jalan\s+"""), "Jl. ")
            .replace(Regex("""(?i)^jenderal\s+"""), "Jend. ")
            .replace(Regex("""(?i)\bjenderal\b"""), "Jend.")
            .replace(Regex("""(?i)\s+"""), " ")
            .trim()
        if (shortened.length <= maxChars) return shortened
        val cut = shortened.take(maxChars - 1)
        val lastSpace = cut.lastIndexOf(' ')
        return (if (lastSpace > maxChars / 2) cut.take(lastSpace) else cut).trimEnd() + "…"
    }
}
