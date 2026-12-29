package com.awd.wristroute

import com.awd.wristroute.model.AppSettings
import com.awd.wristroute.model.BandScreenProfile
import com.awd.wristroute.model.WatchBrand
import com.awd.wristroute.model.WatchFormFactor
import com.awd.wristroute.watch.WatchPreviewDevice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSettingsWatchProfileTest {

    @Test
    fun huaweiIsPrioritizedFirstAndDefaultsToNotificationMode() {
        val defaults = AppSettings()
        assertEquals(WatchBrand.HUAWEI, WatchBrand.entries.first())
        assertEquals(WatchBrand.HUAWEI, defaults.watchBrand)
        assertEquals(WatchFormFactor.ROUND_WATCH, defaults.watchFormFactor)
        assertEquals(WatchPreviewDevice.BAND_NOTIF, defaults.watchPreviewDevice)
        assertFalse(defaults.deviceOnboardingDone)
        assertTrue(defaults.canUseWatchApp)
    }

    @Test
    fun huaweiBandDisablesWatchAppAndUsesNotificationsOnly() {
        val huaweiBand = AppSettings()
            .withBrand(WatchBrand.HUAWEI)
            .withFormFactor(WatchFormFactor.SMARTBAND)
        assertFalse(huaweiBand.canUseWatchApp)
        assertEquals(WatchPreviewDevice.BAND_NOTIF, huaweiBand.watchPreviewDevice)
        assertEquals(BandScreenProfile.STANDARD, huaweiBand.screenProfile)

        val huaweiSquare = huaweiBand.withFormFactor(WatchFormFactor.SQUARE_WATCH)
        assertTrue(huaweiSquare.canUseWatchApp)
        assertEquals(BandScreenProfile.WIDE, huaweiSquare.screenProfile)
    }

    @Test
    fun otherBrandsAreNotificationOnly() {
        for (brand in listOf(
            WatchBrand.SAMSUNG,
            WatchBrand.XIAOMI,
            WatchBrand.AMAZFIT,
            WatchBrand.GARMIN,
            WatchBrand.OTHER
        )) {
            val s = AppSettings().withBrand(brand)
            assertFalse("$brand should be notification-only", s.canUseWatchApp)
            assertEquals(WatchPreviewDevice.BAND_NOTIF, s.watchPreviewDevice)
        }
    }

    @Test
    fun wearOsDisallowsSmartbandAndSupportsStandaloneWatchApp() {
        val wear = AppSettings().withBrand(WatchBrand.WEAR_OS)
        assertTrue(wear.canUseWatchApp)
        assertEquals(WatchFormFactor.ROUND_WATCH, wear.watchFormFactor)
        assertEquals(WatchPreviewDevice.BAND_NOTIF, wear.watchPreviewDevice)

        val clamped = wear.withFormFactor(WatchFormFactor.SMARTBAND)
        assertEquals(WatchFormFactor.ROUND_WATCH, clamped.watchFormFactor)
    }
}
