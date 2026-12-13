package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.SavedLocation
import com.example.data.model.WeatherAlertSettings
import com.example.data.model.WeatherAlertSound
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.weatherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "wetterblick_prefs"
)

data class UserWeatherSettings(
    val useFahrenheit: Boolean = false,
    val manualLocation: SavedLocation? = null,
    val lastKnownGpsLocation: SavedLocation? = null,
    val alertSettings: WeatherAlertSettings = WeatherAlertSettings()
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
            lastNotifiedKey = prefs[Keys.ALERT_LAST_KEY].orEmpty()
        )

        UserWeatherSettings(
            useFahrenheit = prefs[Keys.USE_FAHRENHEIT] ?: false,
            manualLocation = manual,
            lastKnownGpsLocation = lastGps,
            alertSettings = alertSettings
        )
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
