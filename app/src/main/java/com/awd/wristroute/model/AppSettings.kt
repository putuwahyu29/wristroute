package com.awd.wristroute.model

import com.awd.wristroute.watch.WatchAppMode
import com.awd.wristroute.watch.WatchNavSource
import com.awd.wristroute.watch.WatchPreviewDevice

enum class LabelLanguage(val displayName: String) {
    INDONESIAN("Indonesia"),
    ENGLISH("English")
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class ArrowStyle {
    GEOMETRIC_BLOCKS,
    SOLID_PIXEL,
    COMPACT_UNICODE,
    STANDARD_ARROW,
    ASCII_SIMPLE,
    MONO_DOT_GRID,
    TEXT_ONLY
}

enum class BandScreenProfile(val maxTitleChars: Int, val maxStreetChars: Int, val streetMaxLines: Int) {
    COMPACT(maxTitleChars = 14, maxStreetChars = 24, streetMaxLines = 1),
    STANDARD(maxTitleChars = 16, maxStreetChars = 34, streetMaxLines = 2),
    WIDE(maxTitleChars = 22, maxStreetChars = 42, streetMaxLines = 2)
}

/**
 * Target wearable ecosystem ordered with Huawei prioritized first.
 * Kept generic per series so WristRoute stays accurate across generations.
 *
 * Internal watch app policy:
 * - Only Huawei (HarmonyOS AppGallery: Watch GT, Watch, Ultimate, Buds, Fit, D —
 *   NOT Huawei Band) is targeted for the built-in watch app.
 * - Wear OS watches can run the standalone `:wear` APK directly (even without phone).
 * - All other brands & Huawei Band work universally via Notification mode.
 */
enum class WatchBrand(
    val displayName: String,
    val companionAppName: String,
    val companionPackage: String?,
    val supportsWatchApp: Boolean,
    val defaultFormFactor: WatchFormFactor,
    val availableFormFactors: List<WatchFormFactor>
) {
    HUAWEI(
        displayName = "Huawei",
        companionAppName = "Huawei Health",
        companionPackage = "com.huawei.health",
        supportsWatchApp = true,
        defaultFormFactor = WatchFormFactor.ROUND_WATCH,
        availableFormFactors = listOf(
            WatchFormFactor.ROUND_WATCH,
            WatchFormFactor.SQUARE_WATCH,
            WatchFormFactor.SMARTBAND
        )
    ),
    WEAR_OS(
        displayName = "Wear OS",
        companionAppName = "Wear OS",
        companionPackage = "com.google.android.wearable.app",
        supportsWatchApp = true,
        defaultFormFactor = WatchFormFactor.ROUND_WATCH,
        availableFormFactors = listOf(
            WatchFormFactor.ROUND_WATCH,
            WatchFormFactor.SQUARE_WATCH
        )
    ),
    XIAOMI(
        displayName = "Xiaomi",
        companionAppName = "Mi Fitness",
        companionPackage = "com.xiaomi.wearable",
        supportsWatchApp = false,
        defaultFormFactor = WatchFormFactor.SMARTBAND,
        availableFormFactors = listOf(
            WatchFormFactor.SMARTBAND,
            WatchFormFactor.ROUND_WATCH,
            WatchFormFactor.SQUARE_WATCH
        )
    ),
    AMAZFIT(
        displayName = "Amazfit",
        companionAppName = "Zepp",
        companionPackage = "com.huami.watch.hmwatchmanager",
        supportsWatchApp = false,
        defaultFormFactor = WatchFormFactor.ROUND_WATCH,
        availableFormFactors = listOf(
            WatchFormFactor.ROUND_WATCH,
            WatchFormFactor.SQUARE_WATCH,
            WatchFormFactor.SMARTBAND
        )
    ),
    SAMSUNG(
        displayName = "Samsung",
        companionAppName = "Galaxy Wearable",
        companionPackage = "com.samsung.android.app.watchmanager",
        supportsWatchApp = false,
        defaultFormFactor = WatchFormFactor.ROUND_WATCH,
        availableFormFactors = listOf(
            WatchFormFactor.ROUND_WATCH,
            WatchFormFactor.SQUARE_WATCH
        )
    ),
    GARMIN(
        displayName = "Garmin",
        companionAppName = "Garmin Connect",
        companionPackage = "com.garmin.android.apps.connectmobile",
        supportsWatchApp = false,
        defaultFormFactor = WatchFormFactor.ROUND_WATCH,
        availableFormFactors = listOf(
            WatchFormFactor.ROUND_WATCH,
            WatchFormFactor.SQUARE_WATCH
        )
    ),
    OTHER(
        displayName = "Universal",
        companionAppName = "Watch App",
        companionPackage = null,
        supportsWatchApp = false,
        defaultFormFactor = WatchFormFactor.ROUND_WATCH,
        availableFormFactors = listOf(
            WatchFormFactor.ROUND_WATCH,
            WatchFormFactor.SQUARE_WATCH,
            WatchFormFactor.SMARTBAND
        )
    )
}

/**
 * Physical watch display shape used to tailor both notification layout width
 * and the realistic hardware preview mockup.
 */
enum class WatchFormFactor(
    val defaultScreenProfile: BandScreenProfile,
    val defaultPreviewDevice: WatchPreviewDevice
) {
    SMARTBAND(BandScreenProfile.STANDARD, WatchPreviewDevice.BAND_NOTIF),
    ROUND_WATCH(BandScreenProfile.WIDE, WatchPreviewDevice.BAND_NOTIF),
    SQUARE_WATCH(BandScreenProfile.WIDE, WatchPreviewDevice.BAND_NOTIF)
}

/** Official Huawei HarmonyOS AppGallery/Wear Engine watch-app compatibility catalog. */
object HuaweiCompatibility {
    val roundWatchAppSeries = listOf(
        "Watch GT 2 / 2e / 2 Pro / 2022 Premium",
        "Watch GT 3 / GT 3 Pro / GT Runner / GT Cyber",
        "Watch GT 4 / GT 5 / GT 5 Pro",
        "Watch GT 6 / GT 6 Pro / GT 7 / GT 7 Pro",
        "Watch 3 / 3 Pro / 4 / 4 Pro / 5 / 6 / 6 Pro",
        "Watch Ultimate / Ultimate Design / Ultimate 2",
        "Watch Buds / Buds 2"
    )
    val squareWatchAppSeries = listOf(
        "Watch Fit / Fit 2 / Fit 3 / Fit 4 / Fit 4 Pro / Fit 5 / Fit 5 Pro",
        "Watch D / D2 / D3"
    )
    val notificationOnlySeries = listOf(
        "Huawei Band 6 / 7 / 8 / 9 / 10 / 11 (Notifikasi saja)"
    )
}

data class AppSettings(
    val forwardingEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val labelLanguage: LabelLanguage = LabelLanguage.INDONESIAN,
    val arrowStyle: ArrowStyle = ArrowStyle.GEOMETRIC_BLOCKS,
    val watchBrand: WatchBrand = WatchBrand.HUAWEI,
    val watchFormFactor: WatchFormFactor = WatchFormFactor.ROUND_WATCH,
    val screenProfile: BandScreenProfile = BandScreenProfile.WIDE,
    val doubleVibrateNearTurn: Boolean = true,
    val ecoMode: Boolean = false,
    val showEta: Boolean = false,
    val minUpdateIntervalSeconds: Int = 5,
    // Default to BAND_NOTIF so Kirim Tes works immediately via notifications
    // while the HarmonyOS .hap watch app is not yet released.
    val watchPreviewDevice: WatchPreviewDevice = WatchPreviewDevice.BAND_NOTIF,
    val watchNavSource: WatchNavSource = WatchNavSource.GOOGLE_MAPS,
    val watchAppMode: WatchAppMode = WatchAppMode.HUD,
    val deviceOnboardingDone: Boolean = false
) {
    // Always-on optimal defaults kept internally so Settings UI stays clean
    val uppercaseDirection: Boolean get() = true
    val showStreetName: Boolean get() = true
    val rotateNotificationId: Boolean get() = true
    val autoClearOnStop: Boolean get() = true
    val highPriorityAlert: Boolean get() = true
    val distanceThresholdsEnabled: Boolean get() = true

    /**
     * True when the selected brand + form factor supports a companion watch app.
     * Huawei Band series explicitly uses Notification mode only.
     */
    val canUseWatchApp: Boolean
        get() = watchBrand.supportsWatchApp &&
            !(watchBrand == WatchBrand.HUAWEI && watchFormFactor == WatchFormFactor.SMARTBAND)

    /** Applies a new watch brand while keeping compatible mode & screen profile defaults. */
    fun withBrand(brand: WatchBrand): AppSettings {
        val nextForm = brand.defaultFormFactor
        val nextPreview = WatchPreviewDevice.BAND_NOTIF
        return copy(
            watchBrand = brand,
            watchFormFactor = nextForm,
            screenProfile = nextForm.defaultScreenProfile,
            watchPreviewDevice = nextPreview
        )
    }

    /** Applies a new form factor while auto-matching text width & preview mode. */
    fun withFormFactor(formFactor: WatchFormFactor): AppSettings {
        val safeForm = if (formFactor in watchBrand.availableFormFactors) {
            formFactor
        } else {
            watchBrand.defaultFormFactor
        }
        val canWatchApp = watchBrand.supportsWatchApp &&
            !(watchBrand == WatchBrand.HUAWEI && safeForm == WatchFormFactor.SMARTBAND)
        val nextPreview = if (!canWatchApp) WatchPreviewDevice.BAND_NOTIF else watchPreviewDevice
        return copy(
            watchFormFactor = safeForm,
            screenProfile = safeForm.defaultScreenProfile,
            watchPreviewDevice = nextPreview
        )
    }
}
