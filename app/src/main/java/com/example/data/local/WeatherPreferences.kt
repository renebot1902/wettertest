package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AnalyticsConsent
import com.example.data.model.FavoritePlace
import com.example.data.model.SavedLocation
import com.example.data.model.ViewDisplaySettings
import com.example.data.model.WeatherAlertSettings
import com.example.data.model.WeatherAlertSound
import com.example.data.repository.WeatherProEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.weatherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "wetterblick_prefs"
)

data class UserWeatherSettings(
    val useFahrenheit: Boolean = false,
    val manualLocation: SavedLocation? = null,
    val lastKnownGpsLocation: SavedLocation? = null,
    val alertSettings: WeatherAlertSettings = WeatherAlertSettings(),
    val analyticsConsent: AnalyticsConsent = AnalyticsConsent.UNSET,
    val friendDeviceId: String = "",
    val localOpenCount: Int = 0,
    val installCounted: Boolean = false,
    val adminPin: String = "2026",
    val isAdminOwner: Boolean = false,
    val favoritePlaces: List<FavoritePlace> = WeatherProEngine.defaultFavorites,
    val viewSettings: ViewDisplaySettings = ViewDisplaySettings(),
    val pushBannerDismissed: Boolean = false
)

class WeatherPreferences(private val context: Context) {

    private object Keys {
        val USE_FAHRENHEIT = booleanPreferencesKey("use_fahrenheit")
        val HAS_MANUAL = booleanPreferencesKey("has_manual_location")
        val MANUAL_NAME = stringPreferencesKey("manual_name")
        val MANUAL_REGION = stringPreferencesKey("manual_region")
        val MANUAL_LAT = doublePreferencesKey("manual_lat")
        val MANUAL_LON = doublePreferencesKey("manual_lon")

        val HAS_LAST_GPS = booleanPreferencesKey("has_last_gps")
        val GPS_NAME = stringPreferencesKey("gps_name")
        val GPS_REGION = stringPreferencesKey("gps_region")
        val GPS_LAT = doublePreferencesKey("gps_lat")
        val GPS_LON = doublePreferencesKey("gps_lon")

        val ALERT_RAIN = booleanPreferencesKey("alert_rain")
        val ALERT_SNOW = booleanPreferencesKey("alert_snow")
        val ALERT_ICE = booleanPreferencesKey("alert_ice")
        val ALERT_STORM = booleanPreferencesKey("alert_storm")
        val ALERT_LEAD_MIN = intPreferencesKey("alert_lead_min")
        val ALERT_THRESHOLD = intPreferencesKey("alert_threshold")
        val ALERT_SOUND = stringPreferencesKey("alert_sound")
        val ALERT_LAST_KEY = stringPreferencesKey("alert_last_key")
        val ALERT_BG_ENABLED = booleanPreferencesKey("alert_bg_enabled")
        val ALERT_CHECK_INTERVAL = intPreferencesKey("alert_check_interval_min")
        val ALERT_QUIET_HOURS = booleanPreferencesKey("alert_quiet_hours")
        val ALERT_MORNING_BRIEFING = booleanPreferencesKey("alert_morning_briefing")
        val ALERT_LAST_MORNING_DATE = stringPreferencesKey("alert_last_morning_date")
        val ALERT_LAST_BG_CHECK = longPreferencesKey("alert_last_bg_check_ms")
        val PUSH_BANNER_DISMISSED = booleanPreferencesKey("push_banner_dismissed_v1")

        val ANALYTICS_CONSENT = stringPreferencesKey("analytics_consent")
        val FRIEND_DEVICE_ID = stringPreferencesKey("friend_device_id")
        val LOCAL_OPEN_COUNT = intPreferencesKey("local_open_count")
        val INSTALL_COUNTED = booleanPreferencesKey("install_counted_v2")
        val FRIEND_V2_COUNTED = booleanPreferencesKey("friend_counted_v2")
        val ADMIN_PIN = stringPreferencesKey("admin_pin")
        val IS_ADMIN_OWNER = booleanPreferencesKey("is_admin_owner")
        val ADMIN_OWNER_SET = booleanPreferencesKey("admin_owner_explicitly_set")
        val FAVORITES_JSON = stringPreferencesKey("favorites_places_json_v1")
        val VIEW_DISPLAY_JSON = stringPreferencesKey("view_display_settings_v1")
    }

    val settingsFlow: Flow<UserWeatherSettings> = context.weatherDataStore.data.map { prefs ->
        val manual = if (prefs[Keys.HAS_MANUAL] == true) {
            SavedLocation(
                name = prefs[Keys.MANUAL_NAME].orEmpty(),
                region = prefs[Keys.MANUAL_REGION].orEmpty(),
                latitude = prefs[Keys.MANUAL_LAT] ?: 0.0,
                longitude = prefs[Keys.MANUAL_LON] ?: 0.0,
                isGps = false
            )
        } else null

        val lastGps = if (prefs[Keys.HAS_LAST_GPS] == true) {
            SavedLocation(
                name = prefs[Keys.GPS_NAME].orEmpty(),
                region = prefs[Keys.GPS_REGION].orEmpty(),
                latitude = prefs[Keys.GPS_LAT] ?: 0.0,
                longitude = prefs[Keys.GPS_LON] ?: 0.0,
                isGps = true
            )
        } else null

        val alertSettings = WeatherAlertSettings(
            rainEnabled = prefs[Keys.ALERT_RAIN] ?: true,
            snowEnabled = prefs[Keys.ALERT_SNOW] ?: true,
            blackIceEnabled = prefs[Keys.ALERT_ICE] ?: true,
            stormEnabled = prefs[Keys.ALERT_STORM] ?: true,
            leadMinutes = prefs[Keys.ALERT_LEAD_MIN] ?: 120,
            thresholdPercent = prefs[Keys.ALERT_THRESHOLD] ?: 45,
            sound = WeatherAlertSound.fromId(prefs[Keys.ALERT_SOUND]),
            lastNotifiedKey = prefs[Keys.ALERT_LAST_KEY].orEmpty(),
            backgroundCheckEnabled = prefs[Keys.ALERT_BG_ENABLED] ?: true,
            checkIntervalMinutes = prefs[Keys.ALERT_CHECK_INTERVAL] ?: 30,
            quietHoursEnabled = prefs[Keys.ALERT_QUIET_HOURS] ?: true,
            morningBriefingEnabled = prefs[Keys.ALERT_MORNING_BRIEFING] ?: true,
            lastMorningBriefingDate = prefs[Keys.ALERT_LAST_MORNING_DATE].orEmpty(),
            lastBackgroundCheckEpochMs = prefs[Keys.ALERT_LAST_BG_CHECK] ?: 0L
        )

        val customPin = prefs[Keys.ADMIN_PIN]?.takeIf { it.length >= 4 }
        val isAdminOwner = when {
            prefs[Keys.ADMIN_OWNER_SET] == true -> prefs[Keys.IS_ADMIN_OWNER] ?: false
            prefs[Keys.IS_ADMIN_OWNER] == true -> true
            customPin != null -> true
            else -> false
        }

        val favoritePlaces = parseFavoritesJson(prefs[Keys.FAVORITES_JSON])
        val viewSettings = parseViewDisplayJson(prefs[Keys.VIEW_DISPLAY_JSON])

        UserWeatherSettings(
            useFahrenheit = prefs[Keys.USE_FAHRENHEIT] ?: false,
            manualLocation = manual,
            lastKnownGpsLocation = lastGps,
            alertSettings = alertSettings,
            analyticsConsent = AnalyticsConsent.fromId(prefs[Keys.ANALYTICS_CONSENT]),
            friendDeviceId = prefs[Keys.FRIEND_DEVICE_ID].orEmpty(),
            localOpenCount = prefs[Keys.LOCAL_OPEN_COUNT] ?: 0,
            installCounted = prefs[Keys.INSTALL_COUNTED] ?: false,
            adminPin = customPin ?: "2026",
            isAdminOwner = isAdminOwner,
            favoritePlaces = favoritePlaces,
            viewSettings = viewSettings,
            pushBannerDismissed = prefs[Keys.PUSH_BANNER_DISMISSED] ?: false
        )
    }

    private fun parseViewDisplayJson(raw: String?): ViewDisplaySettings {
        if (raw.isNullOrBlank()) return ViewDisplaySettings()
        return runCatching {
            val obj = JSONObject(raw)
            ViewDisplaySettings(
                proExpanded = obj.optBoolean("proExpanded", false),
                detailsExpanded = obj.optBoolean("detailsExpanded", false),
                showRoute = obj.optBoolean("showRoute", true),
                showFavorites = obj.optBoolean("showFavorites", true),
                showDryWindow = obj.optBoolean("showDryWindow", true),
                showIceBio = obj.optBoolean("showIceBio", true),
                showConfidence = obj.optBoolean("showConfidence", true),
                showAirQuality = obj.optBoolean("showAirQuality", true),
                showSkyHistory = obj.optBoolean("showSkyHistory", true),
                showDetails = obj.optBoolean("showDetails", true)
            )
        }.getOrDefault(ViewDisplaySettings())
    }

    suspend fun saveViewDisplaySettings(settings: ViewDisplaySettings) {
        val obj = JSONObject().apply {
            put("proExpanded", settings.proExpanded)
            put("detailsExpanded", settings.detailsExpanded)
            put("showRoute", settings.showRoute)
            put("showFavorites", settings.showFavorites)
            put("showDryWindow", settings.showDryWindow)
            put("showIceBio", settings.showIceBio)
            put("showConfidence", settings.showConfidence)
            put("showAirQuality", settings.showAirQuality)
            put("showSkyHistory", settings.showSkyHistory)
            put("showDetails", settings.showDetails)
        }
        context.weatherDataStore.edit { prefs ->
            prefs[Keys.VIEW_DISPLAY_JSON] = obj.toString()
        }
    }

    private fun parseFavoritesJson(raw: String?): List<FavoritePlace> {
        if (raw.isNullOrBlank()) return WeatherProEngine.defaultFavorites
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim()
                    if (name.isBlank()) continue
                    add(
                        FavoritePlace(
                            name = name,
                            region = obj.optString("region", ""),
                            latitude = obj.optDouble("lat", 0.0),
                            longitude = obj.optDouble("lon", 0.0)
                        )
                    )
                }
            }.ifEmpty { WeatherProEngine.defaultFavorites }
        }.getOrDefault(WeatherProEngine.defaultFavorites)
    }

    suspend fun saveFavorites(places: List<FavoritePlace>) {
        val arr = JSONArray()
        places.take(8).forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("name", p.name)
                    put("region", p.region)
                    put("lat", p.latitude)
                    put("lon", p.longitude)
                }
            )
        }
        context.weatherDataStore.edit { prefs ->
            prefs[Keys.FAVORITES_JSON] = arr.toString()
        }
    }

    suspend fun getSettings(): UserWeatherSettings = settingsFlow.first()

    suspend fun setUseFahrenheit(useFahrenheit: Boolean) {
        context.weatherDataStore.edit { prefs ->
            prefs[Keys.USE_FAHRENHEIT] = useFahrenheit
        }
    }

    suspend fun saveAlertSettings(settings: WeatherAlertSettings) {
        context.weatherDataStore.edit { prefs ->
            prefs[Keys.ALERT_RAIN] = settings.rainEnabled
            prefs[Keys.ALERT_SNOW] = settings.snowEnabled
            prefs[Keys.ALERT_ICE] = settings.blackIceEnabled
            prefs[Keys.ALERT_STORM] = settings.stormEnabled
            prefs[Keys.ALERT_LEAD_MIN] = settings.leadMinutes
            prefs[Keys.ALERT_THRESHOLD] = settings.thresholdPercent
            prefs[Keys.ALERT_SOUND] = settings.sound.id
            prefs[Keys.ALERT_LAST_KEY] = settings.lastNotifiedKey
            prefs[Keys.ALERT_BG_ENABLED] = settings.backgroundCheckEnabled
            prefs[Keys.ALERT_CHECK_INTERVAL] = settings.checkIntervalMinutes
            prefs[Keys.ALERT_QUIET_HOURS] = settings.quietHoursEnabled
            prefs[Keys.ALERT_MORNING_BRIEFING] = settings.morningBriefingEnabled
            prefs[Keys.ALERT_LAST_MORNING_DATE] = settings.lastMorningBriefingDate
            prefs[Keys.ALERT_LAST_BG_CHECK] = settings.lastBackgroundCheckEpochMs
        }
    }

    suspend fun setPushBannerDismissed(dismissed: Boolean) {
        context.weatherDataStore.edit { prefs ->
            prefs[Keys.PUSH_BANNER_DISMISSED] = dismissed
        }
    }

    suspend fun setAnalyticsConsent(consent: AnalyticsConsent): Boolean {
        var isNewFriend = false
        context.weatherDataStore.edit { prefs ->
            prefs[Keys.ANALYTICS_CONSENT] = consent.id
            if (consent == AnalyticsConsent.ACCEPTED) {
                if (prefs[Keys.FRIEND_DEVICE_ID].isNullOrBlank()) {
                    prefs[Keys.FRIEND_DEVICE_ID] = "wb_" + UUID.randomUUID().toString().take(8)
                    isNewFriend = true
                }
            } else if (consent == AnalyticsConsent.ESSENTIAL) {
                prefs.remove(Keys.FRIEND_DEVICE_ID)
            }
        }
        return isNewFriend
    }

    suspend fun incrementLocalOpenCount(): Int {
        var newCount = 1
        context.weatherDataStore.edit { prefs ->
            newCount = (prefs[Keys.LOCAL_OPEN_COUNT] ?: 0) + 1
            prefs[Keys.LOCAL_OPEN_COUNT] = newCount
        }
        return newCount
    }

    suspend fun markInstallCounted(): Boolean {
        var newlyCounted = false
        context.weatherDataStore.edit { prefs ->
            if (prefs[Keys.INSTALL_COUNTED] != true) {
                prefs[Keys.INSTALL_COUNTED] = true
                newlyCounted = true
            }
        }
        return newlyCounted
    }

    suspend fun markFriendV2Counted(): Boolean {
        var newlyCounted = false
        context.weatherDataStore.edit { prefs ->
            if (prefs[Keys.FRIEND_V2_COUNTED] != true) {
                prefs[Keys.FRIEND_V2_COUNTED] = true
                newlyCounted = true
            }
        }
        return newlyCounted
    }

    suspend fun markAdminOwnerDefaultOn() {
        context.weatherDataStore.edit { prefs ->
            if (prefs[Keys.ADMIN_OWNER_SET] != true) {
                prefs[Keys.IS_ADMIN_OWNER] = true
                prefs[Keys.ADMIN_OWNER_SET] = true
            }
        }
    }

    suspend fun setAdminOwnerExcluded(excluded: Boolean) {
        context.weatherDataStore.edit { prefs ->
            prefs[Keys.IS_ADMIN_OWNER] = excluded
            prefs[Keys.ADMIN_OWNER_SET] = true
        }
    }

    suspend fun setAdminPin(newPin: String) {
        if (newPin.length < 4) return
        context.weatherDataStore.edit { prefs ->
            prefs[Keys.ADMIN_PIN] = newPin
        }
    }

    suspend fun saveManualLocation(location: SavedLocation) {
        context.weatherDataStore.edit { prefs ->
            prefs[Keys.HAS_MANUAL] = true
            prefs[Keys.MANUAL_NAME] = location.name
            prefs[Keys.MANUAL_REGION] = location.region
            prefs[Keys.MANUAL_LAT] = location.latitude
            prefs[Keys.MANUAL_LON] = location.longitude
        }
    }

    suspend fun clearManualLocation() {
        context.weatherDataStore.edit { prefs ->
            prefs[Keys.HAS_MANUAL] = false
        }
    }

    suspend fun saveLastGpsLocation(location: SavedLocation) {
        context.weatherDataStore.edit { prefs ->
            prefs[Keys.HAS_LAST_GPS] = true
            prefs[Keys.GPS_NAME] = location.name
            prefs[Keys.GPS_REGION] = location.region
            prefs[Keys.GPS_LAT] = location.latitude
            prefs[Keys.GPS_LON] = location.longitude
        }
    }
}
