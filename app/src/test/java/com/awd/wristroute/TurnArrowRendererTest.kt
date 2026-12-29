package com.awd.wristroute

import com.awd.wristroute.model.AppSettings
import com.awd.wristroute.model.ArrowStyle
import com.awd.wristroute.model.LabelLanguage
import com.awd.wristroute.model.NavigationInstruction
import com.awd.wristroute.model.TurnDirection
import com.awd.wristroute.parser.TurnArrowRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TurnArrowRendererTest {

    @Test
    fun allGeometricAndSolidMatricesHaveUniformDimensions() {
        val blockStyles = listOf(ArrowStyle.GEOMETRIC_BLOCKS, ArrowStyle.SOLID_PIXEL)
        for (style in blockStyles) {
            for (dir in TurnDirection.entries) {
                val matrix = TurnArrowRenderer.rawMatrix(dir, style)
                assertEquals("Direction $dir ($style) must have 5 rows", 5, matrix.size)
                val expectedCols = matrix.first().length
                assertTrue("Direction $dir ($style) width should be 4 or 5", expectedCols in 4..5)
                matrix.forEach { row ->
                    assertEquals("Direction $dir ($style) row '$row' must have $expectedCols cols", expectedCols, row.length)
                }
            }
        }
        val straight = TurnArrowRenderer.rawMatrix(TurnDirection.STRAIGHT, ArrowStyle.GEOMETRIC_BLOCKS)
        assertEquals(".◢◣.", straight.first())
        val left = TurnArrowRenderer.rawMatrix(TurnDirection.LEFT, ArrowStyle.GEOMETRIC_BLOCKS)
        assertEquals(".◢...", left.first())
        val right = TurnArrowRenderer.rawMatrix(TurnDirection.RIGHT, ArrowStyle.GEOMETRIC_BLOCKS)
        assertEquals("...◣.", right.first())
        val merge = TurnArrowRenderer.rawMatrix(TurnDirection.MERGE, ArrowStyle.GEOMETRIC_BLOCKS)
        assertEquals(".◢◣.", merge.first())
        val uTurnLeft = TurnArrowRenderer.rawMatrix(TurnDirection.U_TURN_LEFT, ArrowStyle.GEOMETRIC_BLOCKS)
        val uTurnRight = TurnArrowRenderer.rawMatrix(TurnDirection.U_TURN_RIGHT, ArrowStyle.GEOMETRIC_BLOCKS)
        assertFalse("U_TURN_LEFT should not use emoji triangle ▼", uTurnLeft.joinToString("").contains('▼'))
        assertFalse("U_TURN_RIGHT should not use emoji triangle ▼", uTurnRight.joinToString("").contains('▼'))
        assertEquals("◥■◤.■", uTurnLeft.last())
        assertEquals("■.◥■◤", uTurnRight.last())
    }

    @Test
    fun formatsLeftTurnNotificationUsingHangulFillerSpacer() {
        val instruction = NavigationInstruction(
            direction = TurnDirection.LEFT,
            distanceText = "200 m",
            distanceMeters = 200,
            streetName = "Jl. Jend. Sudirman",
            etaText = "12 mnt · 4,8 km"
        )
        val settings = AppSettings(
            arrowStyle = ArrowStyle.GEOMETRIC_BLOCKS,
            labelLanguage = LabelLanguage.INDONESIAN,
            showEta = false
        )

        val formatted = TurnArrowRenderer.format(instruction, settings)
        assertEquals("200 m · KIRI", formatted.title)
        assertTrue(formatted.body.endsWith("\nJl. Jend. Sudirman"))
        assertFalse(formatted.body.contains("12 mnt"))
        assertTrue(formatted.arrowBlock.contains('\u3164'))
        assertTrue(formatted.arrowBlock.contains('◢'))
        assertTrue(formatted.arrowBlock.contains('■'))
        assertTrue(formatted.arrowBlock.contains('◥'))
    }

    @Test
    fun newUniversalArrowStylesRenderCleanly() {
        val ascii = TurnArrowRenderer.renderArrow(TurnDirection.U_TURN_LEFT, ArrowStyle.ASCII_SIMPLE)
        assertEquals("<-U", ascii)
        assertTrue(ascii.all { it.code in 32..126 })

        val std = TurnArrowRenderer.renderArrow(TurnDirection.LEFT, ArrowStyle.STANDARD_ARROW)
        assertEquals("←", std)

        val dot = TurnArrowRenderer.renderArrow(TurnDirection.LEFT, ArrowStyle.MONO_DOT_GRID)
        assertTrue(dot.contains('●'))
        assertFalse(dot.contains('\u3164'))

        val textOnlyFormatted = TurnArrowRenderer.format(
            NavigationInstruction(TurnDirection.RIGHT, "100 m", streetName = "Jl. Thamrin"),
            AppSettings(arrowStyle = ArrowStyle.TEXT_ONLY, labelLanguage = LabelLanguage.INDONESIAN)
        )
        assertEquals("", textOnlyFormatted.arrowBlock)
        assertEquals("Jl. Thamrin", textOnlyFormatted.body)
    }

    @Test
    fun allWatchTitlesStayCompactWithoutTruncation() {
        for (lang in LabelLanguage.entries) {
            val settings = AppSettings(labelLanguage = lang, screenProfile = com.awd.wristroute.model.BandScreenProfile.STANDARD)
            for (dir in TurnDirection.entries) {
                val instruction = NavigationInstruction(
                    direction = dir,
                    distanceText = "300 m",
                    distanceMeters = 300,
                    roundaboutExit = if (dir == TurnDirection.ROUNDABOUT) 2 else null,
                    streetName = "Jalan Jenderal Sudirman, Jakarta Selatan"
                )
                val formatted = TurnArrowRenderer.format(instruction, settings)
                assertTrue(
                    "Title '${formatted.title}' ($lang / $dir) exceeds 16 chars",
                    formatted.title.length <= 16
                )
                assertFalse(
                    "Street '${formatted.streetLine}' should drop trailing city suffix",
                    formatted.streetLine?.contains("Jakarta") == true
                )
            }
        }
    }

    @Test
    fun compactStyleUsesNonEmojiGeometricSymbols() {
        val rendered = TurnArrowRenderer.renderArrow(
            direction = TurnDirection.ROUNDABOUT,
            style = ArrowStyle.COMPACT_UNICODE
        )
        assertEquals("○", rendered)

        val emojiArrows = setOf("⬆", "⬅", "➡", "↖", "↗", "↙", "↘", "↩", "↪", "⟳")
        for (dir in TurnDirection.entries) {
            val symbol = TurnArrowRenderer.renderArrow(dir, ArrowStyle.COMPACT_UNICODE)
            assertFalse("Direction $dir should not use emoji arrow '$symbol'", symbol in emojiArrows)
        }
    }

    @Test
    fun englishRoundaboutIncludesExitNumber() {
        val instruction = NavigationInstruction(
            direction = TurnDirection.ROUNDABOUT,
            distanceText = "150 m",
            roundaboutExit = 2,
            streetName = "Main St"
        )
        val settings = AppSettings(labelLanguage = LabelLanguage.ENGLISH)
        val formatted = TurnArrowRenderer.format(instruction, settings)
        assertEquals("150 m · EXIT 2", formatted.title)
    }

    @Test
    fun screenProfilesRespectTitleAndStreetBounds() {
        val instruction = NavigationInstruction(
            direction = TurnDirection.SHARP_LEFT,
            distanceText = "300 m",
            roundaboutExit = null,
            streetName = "Jalan Jenderal Sudirman Panjang Sekali"
        )
        for (profile in com.awd.wristroute.model.BandScreenProfile.entries) {
            val formatted = TurnArrowRenderer.format(
                instruction,
                AppSettings(screenProfile = profile, labelLanguage = LabelLanguage.INDONESIAN)
            )
            assertTrue(
                "Profile $profile title '${formatted.title}' exceeds ${profile.maxTitleChars}",
                formatted.title.length <= profile.maxTitleChars
            )
            assertTrue(
                "Profile $profile street '${formatted.streetLine}' exceeds ${profile.maxStreetChars}",
                (formatted.streetLine?.length ?: 0) <= profile.maxStreetChars
            )
        }
    }
}
