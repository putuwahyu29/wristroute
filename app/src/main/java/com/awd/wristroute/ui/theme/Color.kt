package com.awd.wristroute.ui.theme

import androidx.compose.ui.graphics.Color

// WristRoute blue identity, sampled from the app logo:
// deep navy surfaces, cyan route accent, blue secondary tones.
// Symbol names are kept stable for existing call sites; values are blue.

// Light palette
val TealPrimary = Color(0xFF0369A1)
val OnTealPrimary = Color(0xFFFFFFFF)
val TealPrimaryContainer = Color(0xFFD6EBFB)
val OnTealPrimaryContainer = Color(0xFF07304D)

val TealSecondary = Color(0xFF3D5A80)
val OnTealSecondary = Color(0xFFFFFFFF)
val TealSecondaryContainer = Color(0xFFDCE8F7)
val OnTealSecondaryContainer = Color(0xFF16283F)

val AmberTertiary = Color(0xFF1D6FD1)
val AmberTertiaryContainer = Color(0xFFDCEBFD)
val OnAmberTertiaryContainer = Color(0xFF0B2A4A)

val LightBackground = Color(0xFFF2F7FE)
val LightSurface = Color(0xFFF2F7FE)
val LightSurfaceContainerLow = Color(0xFFFFFFFF)
val LightSurfaceContainer = Color(0xFFE3EDFA)
val LightSurfaceContainerHigh = Color(0xFFD3E2F5)
val LightOnSurface = Color(0xFF0B1B33)
val LightOnSurfaceVariant = Color(0xFF47617F)
val LightOutline = Color(0xFF7C97B5)
val LightOutlineVariant = Color(0xFFC9D9EC)

// Dark palette — navy like the logo, not neutral graphite
val DarkPrimary = Color(0xFF38BDF8)
val DarkOnPrimary = Color(0xFF04263B)
val DarkPrimaryContainer = Color(0xFF0E3A5C)
val DarkOnPrimaryContainer = Color(0xFFBAE6FD)

val DarkSecondary = Color(0xFF93C5FD)
val DarkSecondaryContainer = Color(0xFF1E3A5F)
val DarkOnSecondaryContainer = Color(0xFFDBEAFE)

val DarkTertiary = Color(0xFF22D3EE)
val DarkTertiaryContainer = Color(0xFF123A52)
val DarkOnTertiaryContainer = Color(0xFFA5F3FC)

val DarkBackground = Color(0xFF060F26)
val DarkSurface = Color(0xFF060F26)
val DarkSurfaceContainerLow = Color(0xFF0B1733)
val DarkSurfaceContainer = Color(0xFF101E42)
val DarkSurfaceContainerHigh = Color(0xFF17294F)
val DarkOnSurface = Color(0xFFF2F7FF)
val DarkOnSurfaceVariant = Color(0xFFA8BCD8)
val DarkOutline = Color(0xFF5B7299)
val DarkOutlineVariant = Color(0xFF1D2F52)

// Band bezel preview colors (matching real watch/band OLED displays)
val BandBezelOuter = Color(0xFF16233F)
val BandBezelInner = Color(0xFF0A1428)
val BandScreen = Color(0xFF000000)
val BandBubbleOrange = Color(0xFF22D3EE)
val BandBubbleRing = Color(0xFF38BDF8)
val BandTextPrimary = Color(0xFFF2F7FF)
val BandTextSecondary = Color(0xFF9FB6D4)

// Restrained status tones — blue family only, no cream/orange/green blocks.
// Containers are dark navy so they sit cleanly on the dark UI; screens that
// need theme-aware containers use MaterialTheme colorScheme roles instead.
val StatusSuccess = Color(0xFF38BDF8)
val StatusSuccessContainer = Color(0xFF0E3A5C)
val StatusWarning = Color(0xFF7DD3FC)
val StatusWarningContainer = Color(0xFF12314F)
val StatusError = Color(0xFFF2B8B5)
val StatusErrorContainer = Color(0xFF4A1F24)
