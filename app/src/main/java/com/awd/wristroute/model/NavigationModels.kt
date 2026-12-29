package com.awd.wristroute.model

enum class TurnDirection {
    STRAIGHT,
    LEFT,
    RIGHT,
    SLIGHT_LEFT,
    SLIGHT_RIGHT,
    SHARP_LEFT,
    SHARP_RIGHT,
    KEEP_LEFT,
    KEEP_RIGHT,
    U_TURN_LEFT,
    U_TURN_RIGHT,
    ROUNDABOUT,
    MERGE,
    ARRIVE;

    fun label(language: LabelLanguage, roundaboutExit: Int? = null): String {
        return when (language) {
            LabelLanguage.INDONESIAN -> when (this) {
                STRAIGHT -> "Lurus"
                LEFT -> "Kiri"
                RIGHT -> "Kanan"
                SLIGHT_LEFT -> "Serong Kiri"
                SLIGHT_RIGHT -> "Serong Kanan"
                SHARP_LEFT -> "Tajam Kiri"
                SHARP_RIGHT -> "Tajam Kanan"
                KEEP_LEFT -> "Tetap Kiri"
                KEEP_RIGHT -> "Tetap Kanan"
                U_TURN_LEFT -> "Putar Balik"
                U_TURN_RIGHT -> "Putar Balik"
                ROUNDABOUT -> if (roundaboutExit != null) "Bundaran $roundaboutExit" else "Bundaran"
                MERGE -> "Gabung"
                ARRIVE -> "Tiba"
            }
            LabelLanguage.ENGLISH -> when (this) {
                STRAIGHT -> "Straight"
                LEFT -> "Left"
                RIGHT -> "Right"
                SLIGHT_LEFT -> "Slight Left"
                SLIGHT_RIGHT -> "Slight Right"
                SHARP_LEFT -> "Sharp Left"
                SHARP_RIGHT -> "Sharp Right"
                KEEP_LEFT -> "Keep Left"
                KEEP_RIGHT -> "Keep Right"
                U_TURN_LEFT -> "U-Turn"
                U_TURN_RIGHT -> "U-Turn"
                ROUNDABOUT -> if (roundaboutExit != null) "Exit $roundaboutExit" else "Roundabout"
                MERGE -> "Merge"
                ARRIVE -> "Arrive"
            }
        }
    }

    /**
     * Compact uppercase-friendly label tailored for narrow smartwatch/band screens
     * so notification titles never get clipped with ellipsis (e.g. "300m · T. KIRI").
     */
    fun watchLabel(language: LabelLanguage, roundaboutExit: Int? = null): String {
        return when (language) {
            LabelLanguage.INDONESIAN -> when (this) {
                STRAIGHT -> "LURUS"
                LEFT -> "KIRI"
                RIGHT -> "KANAN"
                SLIGHT_LEFT -> "S. KIRI"
                SLIGHT_RIGHT -> "S. KANAN"
                SHARP_LEFT -> "T. KIRI"
                SHARP_RIGHT -> "T. KANAN"
                KEEP_LEFT -> "J. KIRI"
                KEEP_RIGHT -> "J. KANAN"
                U_TURN_LEFT, U_TURN_RIGHT -> "P. BALIK"
                ROUNDABOUT -> if (roundaboutExit != null) "KELUAR $roundaboutExit" else "BUNDARAN"
                MERGE -> "GABUNG"
                ARRIVE -> "TIBA"
            }
            LabelLanguage.ENGLISH -> when (this) {
                STRAIGHT -> "STRAIGHT"
                LEFT -> "LEFT"
                RIGHT -> "RIGHT"
                SLIGHT_LEFT -> "SL. LEFT"
                SLIGHT_RIGHT -> "SL. RIGHT"
                SHARP_LEFT -> "SH. LEFT"
                SHARP_RIGHT -> "SH. RIGHT"
                KEEP_LEFT -> "KP. LEFT"
                KEEP_RIGHT -> "KP. RIGHT"
                U_TURN_LEFT, U_TURN_RIGHT -> "U-TURN"
                ROUNDABOUT -> if (roundaboutExit != null) "EXIT $roundaboutExit" else "ROUNDABT"
                MERGE -> "MERGE"
                ARRIVE -> "ARRIVE"
            }
        }
    }
}

data class NavigationInstruction(
    val direction: TurnDirection,
    val distanceText: String? = null,
    val distanceMeters: Int? = null,
    val streetName: String? = null,
    val etaText: String? = null,
    val roundaboutExit: Int? = null,
    val rawTitle: String = "",
    val rawText: String = "",
    val rawSubText: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

data class FormattedBandNotification(
    val title: String,
    val body: String,
    val arrowBlock: String,
    val streetLine: String?
)
