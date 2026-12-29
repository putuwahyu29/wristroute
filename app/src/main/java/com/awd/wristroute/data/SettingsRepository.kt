package com.awd.wristroute.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.awd.wristroute.model.AppSettings
import com.awd.wristroute.model.ArrowStyle
import com.awd.wristroute.model.BandScreenProfile
import com.awd.wristroute.model.LabelLanguage
import com.awd.wristroute.model.ThemeMode
import com.awd.wristroute.model.WatchBrand
import com.awd.wristroute.model.WatchFormFactor
import com.awd.wristroute.watch.WatchAppMode
import com.awd.wristroute.watch.WatchNavSource
import com.awd.wristroute.watch.WatchPreviewDevice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.navBandDataStore: DataStore<Preferences> by preferencesDataStore(name = "navband_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val FORWARDING_ENABLED = booleanPreferencesKey("forwarding_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ARROW_STYLE = stringPreferencesKey("arrow_style")
        val WATCH_BRAND = stringPreferencesKey("watch_brand")
        val WATCH_FORM_FACTOR = stringPreferencesKey("watch_form_factor")
        val SCREEN_PROFILE = stringPreferencesKey("screen_profile")
        val DOUBLE_VIBRATE_NEAR_TURN = booleanPreferencesKey("double_vibrate_near_turn")
        val ECO_MODE = booleanPreferencesKey("eco_mode")
        val LABEL_LANGUAGE = stringPreferencesKey("label_language")
        val SHOW_ETA = booleanPreferencesKey("show_eta")
        val MIN_UPDATE_INTERVAL = intPreferencesKey("min_update_interval_seconds")
        val WATCH_PREVIEW_DEVICE = stringPreferencesKey("watch_preview_device")
        val WATCH_NAV_SOURCE = stringPreferencesKey("watch_nav_source")
        val WATCH_APP_MODE = stringPreferencesKey("watch_app_mode")
        val WATCH_PROFILE_V2 = booleanPreferencesKey("watch_profile_v2")
        val DEVICE_ONBOARDING_DONE = booleanPreferencesKey("device_onboarding_done")
    }

    val settingsFlow: Flow<AppSettings> = context.navBandDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> prefs.toAppSettings() }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.navBandDataStore.edit { prefs ->
            val updated = transform(prefs.toAppSettings())
            prefs[Keys.FORWARDING_ENABLED] = updated.forwardingEnabled
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.ARROW_STYLE] = updated.arrowStyle.name
            prefs[Keys.WATCH_BRAND] = updated.watchBrand.name
            prefs[Keys.WATCH_FORM_FACTOR] = updated.watchFormFactor.name
            prefs[Keys.SCREEN_PROFILE] = updated.screenProfile.name
            prefs[Keys.DOUBLE_VIBRATE_NEAR_TURN] = updated.doubleVibrateNearTurn
            prefs[Keys.ECO_MODE] = updated.ecoMode
            prefs[Keys.LABEL_LANGUAGE] = updated.labelLanguage.name
            prefs[Keys.SHOW_ETA] = updated.showEta
            prefs[Keys.MIN_UPDATE_INTERVAL] = updated.minUpdateIntervalSeconds.coerceIn(2, 30)
            prefs[Keys.WATCH_PREVIEW_DEVICE] = updated.watchPreviewDevice.name
            prefs[Keys.WATCH_NAV_SOURCE] = updated.watchNavSource.name
            prefs[Keys.WATCH_APP_MODE] = updated.watchAppMode.name
            prefs[Keys.WATCH_PROFILE_V2] = true
            prefs[Keys.DEVICE_ONBOARDING_DONE] = updated.deviceOnboardingDone
        }
    }

    private fun Preferences.toAppSettings(): AppSettings {
        val brand = this[Keys.WATCH_BRAND]
            ?.let { name -> WatchBrand.entries.firstOrNull { it.name == name } }
            ?: WatchBrand.HUAWEI
        var formFactor = this[Keys.WATCH_FORM_FACTOR]
            ?.let { name -> WatchFormFactor.entries.firstOrNull { it.name == name } }
            ?: brand.defaultFormFactor
        if (formFactor !in brand.availableFormFactors) {
            formFactor = brand.defaultFormFactor
        }
        val screenProfile = this[Keys.SCREEN_PROFILE]
            ?.let { name -> BandScreenProfile.entries.firstOrNull { it.name == name } }
            ?: formFactor.defaultScreenProfile
        var previewDevice = this[Keys.WATCH_PREVIEW_DEVICE]
            ?.let { name -> WatchPreviewDevice.entries.firstOrNull { it.name == name } }
            ?: WatchPreviewDevice.BAND_NOTIF
        val canWatchApp = brand.supportsWatchApp &&
            !(brand == WatchBrand.HUAWEI && formFactor == WatchFormFactor.SMARTBAND)
        if (!canWatchApp) {
            previewDevice = WatchPreviewDevice.BAND_NOTIF
        }
        return AppSettings(
            forwardingEnabled = this[Keys.FORWARDING_ENABLED] ?: true,
            themeMode = this[Keys.THEME_MODE]
                ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                ?: ThemeMode.SYSTEM,
            arrowStyle = this[Keys.ARROW_STYLE]
                ?.let { name -> ArrowStyle.entries.firstOrNull { it.name == name } }
                ?: ArrowStyle.GEOMETRIC_BLOCKS,
            watchBrand = brand,
            watchFormFactor = formFactor,
            screenProfile = screenProfile,
            doubleVibrateNearTurn = this[Keys.DOUBLE_VIBRATE_NEAR_TURN] ?: true,
            ecoMode = this[Keys.ECO_MODE] ?: false,
            labelLanguage = this[Keys.LABEL_LANGUAGE]
                ?.let { name -> LabelLanguage.entries.firstOrNull { it.name == name } }
                ?: LabelLanguage.INDONESIAN,
            showEta = this[Keys.SHOW_ETA] ?: false,
            minUpdateIntervalSeconds = (this[Keys.MIN_UPDATE_INTERVAL] ?: 5).coerceIn(2, 30),
            watchPreviewDevice = previewDevice,
            watchNavSource = this[Keys.WATCH_NAV_SOURCE]
                ?.let { name -> WatchNavSource.entries.firstOrNull { it.name == name } }
                ?: WatchNavSource.GOOGLE_MAPS,
            watchAppMode = this[Keys.WATCH_APP_MODE]
                ?.let { name -> WatchAppMode.entries.firstOrNull { it.name == name } }
                ?: WatchAppMode.HUD,
            deviceOnboardingDone = this[Keys.DEVICE_ONBOARDING_DONE] ?: false
        )
    }
}
