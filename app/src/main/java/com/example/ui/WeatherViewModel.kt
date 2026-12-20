package com.example.ui

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.alerts.AlertSoundSynthesizer
import com.example.alerts.WeatherBackgroundScheduler
import com.example.alerts.WeatherHazardEvaluator
import com.example.alerts.WeatherNotificationDispatcher
import com.example.data.local.WeatherPreferences
import com.example.data.location.LocationTracker
import com.example.data.model.AnalyticsConsent
import com.example.data.model.FavoritePlace
import com.example.data.model.FavoritePlaceWeather
import com.example.data.model.FriendsAdminStats
import com.example.data.model.LocationSearchResult
import com.example.data.model.RadarDataBundle
import com.example.data.model.RadarLayer
import com.example.data.model.RouteWeatherUiState
import com.example.data.model.SavedLocation
import com.example.data.model.UpcomingHazard
import com.example.data.model.ViewDisplaySettings
import com.example.data.model.WeatherAlertSettings
import com.example.data.model.WeatherAlertSound
import com.example.data.model.WeatherProInsights
import com.example.data.model.WeatherSnapshot
import com.example.data.repository.RouteWeatherEngine
import com.example.data.repository.TelemetryKeys
import com.example.data.repository.WeatherProEngine
import com.example.data.repository.WeatherRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data object NeedsLocationPermission : WeatherUiState
    data class Success(
        val snapshot: WeatherSnapshot,
        val isRefreshing: Boolean = false
    ) : WeatherUiState
    data class Error(
        @StringRes val messageRes: Int,
        val isLocationError: Boolean = false
    ) : WeatherUiState
}

data class SearchUiState(
    val isVisible: Boolean = false,
    val query: String = "",
    val isSearching: Boolean = false,
    val results: List<LocationSearchResult> = emptyList(),
    val hasSearched: Boolean = false
)

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WeatherRepository(
        locationTracker = LocationTracker(application.applicationContext),
        preferences = WeatherPreferences(application.applicationContext)
    )
    private val notificationDispatcher = WeatherNotificationDispatcher(application.applicationContext)

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private val _useFahrenheit = MutableStateFlow(false)
    val useFahrenheit: StateFlow<Boolean> = _useFahrenheit.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _alertSettings = MutableStateFlow(WeatherAlertSettings())
    val alertSettings: StateFlow<WeatherAlertSettings> = _alertSettings.asStateFlow()

    private val _upcomingHazard = MutableStateFlow<UpcomingHazard?>(null)
    val upcomingHazard: StateFlow<UpcomingHazard?> = _upcomingHazard.asStateFlow()

    private val _isAlertSheetVisible = MutableStateFlow(false)
    val isAlertSheetVisible: StateFlow<Boolean> = _isAlertSheetVisible.asStateFlow()

    private val _hasNotificationPermission = MutableStateFlow(notificationDispatcher.hasNotificationPermission())
    val hasNotificationPermission: StateFlow<Boolean> = _hasNotificationPermission.asStateFlow()

    private val _pushBannerDismissed = MutableStateFlow(false)
    val pushBannerDismissed: StateFlow<Boolean> = _pushBannerDismissed.asStateFlow()

    private val _radarData = MutableStateFlow(RadarDataBundle())
    val radarData: StateFlow<RadarDataBundle> = _radarData.asStateFlow()

    private val _activeRadarLayer = MutableStateFlow(RadarLayer.RAIN)
    val activeRadarLayer: StateFlow<RadarLayer> = _activeRadarLayer.asStateFlow()

    private val _analyticsConsent = MutableStateFlow(AnalyticsConsent.UNSET)
    val analyticsConsent: StateFlow<AnalyticsConsent> = _analyticsConsent.asStateFlow()

    private val _showConsentCard = MutableStateFlow(false)
    val showConsentCard: StateFlow<Boolean> = _showConsentCard.asStateFlow()

    private val _friendDeviceId = MutableStateFlow("")
    val friendDeviceId: StateFlow<String> = _friendDeviceId.asStateFlow()

    private val _localOpenCount = MutableStateFlow(0)
    val localOpenCount: StateFlow<Int> = _localOpenCount.asStateFlow()

    private val _adminPin = MutableStateFlow("2026")
    val adminPin: StateFlow<String> = _adminPin.asStateFlow()

    private val _isAdminSheetVisible = MutableStateFlow(false)
    val isAdminSheetVisible: StateFlow<Boolean> = _isAdminSheetVisible.asStateFlow()

    private val _adminStats = MutableStateFlow(FriendsAdminStats())
    val adminStats: StateFlow<FriendsAdminStats> = _adminStats.asStateFlow()

    private val _isAdminOwner = MutableStateFlow(false)
    val isAdminOwner: StateFlow<Boolean> = _isAdminOwner.asStateFlow()

    private val _proInsights = MutableStateFlow<WeatherProInsights?>(null)
    val proInsights: StateFlow<WeatherProInsights?> = _proInsights.asStateFlow()

    private val _favoritePlaces = MutableStateFlow<List<FavoritePlace>>(WeatherProEngine.defaultFavorites)
    val favoritePlaces: StateFlow<List<FavoritePlace>> = _favoritePlaces.asStateFlow()

    private val _favoritesWeather = MutableStateFlow<List<FavoritePlaceWeather>>(emptyList())
    val favoritesWeather: StateFlow<List<FavoritePlaceWeather>> = _favoritesWeather.asStateFlow()

    private val _routeWeather = MutableStateFlow(RouteWeatherUiState())
    val routeWeather: StateFlow<RouteWeatherUiState> = _routeWeather.asStateFlow()

    private val _viewSettings = MutableStateFlow(ViewDisplaySettings())
    val viewSettings: StateFlow<ViewDisplaySettings> = _viewSettings.asStateFlow()

    private val _isSettingsSheetVisible = MutableStateFlow(false)
    val isSettingsSheetVisible: StateFlow<Boolean> = _isSettingsSheetVisible.asStateFlow()

    private var searchJob: Job? = null
    private var loadJob: Job? = null
    private var radarJob: Job? = null
    private var proJob: Job? = null
    private var favJob: Job? = null
    private var routeJob: Job? = null
    private var sessionTelemetrySent = false

    init {
        viewModelScope.launch {
            repository.preferences.settingsFlow.collect { settings ->
                _useFahrenheit.value = settings.useFahrenheit
                _alertSettings.value = settings.alertSettings
                _analyticsConsent.value = settings.analyticsConsent
                _friendDeviceId.value = settings.friendDeviceId
                _localOpenCount.value = settings.localOpenCount
                _adminPin.value = settings.adminPin
                _isAdminOwner.value = settings.isAdminOwner
                _viewSettings.value = settings.viewSettings
                _pushBannerDismissed.value = settings.pushBannerDismissed
                val hasNotifPerm = notificationDispatcher.hasNotificationPermission()
                _hasNotificationPermission.value = hasNotifPerm
                WeatherBackgroundScheduler.syncSchedule(
                    context = getApplication(),
                    settings = settings.alertSettings,
                    hasNotificationPermission = hasNotifPerm
                )
                val favChanged = _favoritePlaces.value != settings.favoritePlaces
                _favoritePlaces.value = settings.favoritePlaces
                if (favChanged || _favoritesWeather.value.isEmpty()) {
                    loadFavoritesComparison(settings.favoritePlaces)
                }
                if (settings.analyticsConsent == AnalyticsConsent.UNSET && !settings.isAdminOwner) {
                    _showConsentCard.value = true
                }
                val currentSnap = (_uiState.value as? WeatherUiState.Success)?.snapshot
                if (currentSnap != null) {
                    _upcomingHazard.value = WeatherHazardEvaluator.evaluate(currentSnap, settings.alertSettings)
                }
            }
        }

        // Count local app open and send anonymous global telemetry if user consented and is not the admin owner
        viewModelScope.launch {
            repository.preferences.incrementLocalOpenCount()
            val settings = repository.preferences.getSettings()
            if (settings.analyticsConsent == AnalyticsConsent.ACCEPTED && !settings.isAdminOwner && !sessionTelemetrySent) {
                sessionTelemetrySent = true
                if (repository.preferences.markFriendV2Counted()) {
                    repository.recordTelemetryHit(TelemetryKeys.FRIENDS)
                }
                repository.recordTelemetryHit(TelemetryKeys.OPENS)
                if (repository.preferences.markInstallCounted()) {
                    repository.recordTelemetryHit(TelemetryKeys.INSTALLS)
                }
            }
        }

        loadWeather(isRefresh = false)

        // Periodic background check every 10 minutes while active
        viewModelScope.launch {
            while (isActive) {
                delay(600_000L)
                if (_uiState.value is WeatherUiState.Success) {
                    loadWeather(isRefresh = true)
                }
            }
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        val nowGranted = granted || notificationDispatcher.hasNotificationPermission()
        _hasNotificationPermission.value = nowGranted
        val currentAlerts = _alertSettings.value
        WeatherBackgroundScheduler.syncSchedule(
            context = getApplication(),
            settings = currentAlerts,
            hasNotificationPermission = nowGranted
        )
        if (nowGranted) {
            WeatherBackgroundScheduler.runImmediateCheck(getApplication())
            viewModelScope.launch {
                val place = (_uiState.value as? WeatherUiState.Success)?.snapshot?.location?.name
                    ?: "deinem Standort"
                notificationDispatcher.sendMorningBriefingNotification(
                    title = "WetterBlick Push-Alarm aktiv",
                    body = "Automatische Warnungen prüfen ab sofort alle ${currentAlerts.checkIntervalMinutes} Min. im Hintergrund für $place.",
                    notificationId = 4098
                )
            }
        }
    }

    fun dismissPushBanner() {
        _pushBannerDismissed.value = true
        viewModelScope.launch {
            repository.preferences.setPushBannerDismissed(true)
        }
    }

    fun triggerBackgroundCheckNow() {
        WeatherBackgroundScheduler.runImmediateCheck(getApplication())
    }

    fun onPermissionResult(granted: Boolean) {
        if (granted) {
            viewModelScope.launch {
                repository.preferences.clearManualLocation()
                loadWeather(isRefresh = false)
            }
        } else {
            val current = _uiState.value
            if (current !is WeatherUiState.Success) {
                _uiState.value = WeatherUiState.NeedsLocationPermission
            }
        }
    }

    fun loadWeather(isRefresh: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val existingSuccess = _uiState.value as? WeatherUiState.Success
            if (isRefresh && existingSuccess != null) {
                _uiState.value = existingSuccess.copy(isRefreshing = true)
            } else if (existingSuccess == null) {
                _uiState.value = WeatherUiState.Loading
            }

            val settings = repository.preferences.getSettings()
            val manualLocation = settings.manualLocation

            val targetLocation: SavedLocation? = if (manualLocation != null) {
                manualLocation
            } else if (repository.hasLocationPermission()) {
                repository.resolveCurrentGpsLocation()
            } else {
                _uiState.value = WeatherUiState.NeedsLocationPermission
                return@launch
            }

            if (targetLocation == null) {
                _uiState.value = WeatherUiState.Error(
                    messageRes = R.string.error_no_location,
                    isLocationError = true
                )
                return@launch
            }

            runCatching {
                repository.fetchWeather(targetLocation)
            }.onSuccess { snapshot ->
                _uiState.value = WeatherUiState.Success(
                    snapshot = snapshot,
                    isRefreshing = false
                )
                evaluateAndNotify(snapshot, settings.alertSettings)
                loadRadarData(targetLocation.latitude, targetLocation.longitude)
                loadProInsights(snapshot)
            }.onFailure {
                if (existingSuccess != null && isRefresh) {
                    _uiState.value = existingSuccess.copy(isRefreshing = false)
                } else {
                    _uiState.value = WeatherUiState.Error(
                        messageRes = R.string.error_network,
                        isLocationError = false
                    )
                }
            }
        }
    }

    private fun loadProInsights(snapshot: WeatherSnapshot) {
        proJob?.cancel()
        proJob = viewModelScope.launch {
            val insights = runCatching { repository.fetchProInsights(snapshot) }.getOrNull()
            if (insights != null) {
                _proInsights.value = insights
            }
        }
    }

    private fun loadFavoritesComparison(places: List<FavoritePlace>) {
        favJob?.cancel()
        favJob = viewModelScope.launch {
            val compared = runCatching { repository.fetchFavoritesComparison(places) }.getOrDefault(emptyList())
            if (compared.isNotEmpty()) {
                _favoritesWeather.value = compared
            }
        }
    }

    fun toggleCurrentLocationFavorite() {
        val snap = (_uiState.value as? WeatherUiState.Success)?.snapshot ?: return
        viewModelScope.launch {
            val cur = _favoritePlaces.value
            val exists = cur.any { it.name.equals(snap.location.name, ignoreCase = true) }
            val updated = if (exists) {
                cur.filterNot { it.name.equals(snap.location.name, ignoreCase = true) }
                    .ifEmpty { WeatherProEngine.defaultFavorites }
            } else {
                (listOf(
                    FavoritePlace(
                        name = snap.location.name,
                        region = snap.location.region,
                        latitude = snap.location.latitude,
                        longitude = snap.location.longitude
                    )
                ) + cur).take(8)
            }
            repository.preferences.saveFavorites(updated)
        }
    }

    fun addFavoriteByQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        viewModelScope.launch {
            val found = runCatching { repository.searchCities(trimmed) }.getOrDefault(emptyList()).firstOrNull()
                ?: return@launch
            val cur = _favoritePlaces.value.filterNot { it.name.equals(found.name, ignoreCase = true) }
            val updated = (listOf(
                FavoritePlace(
                    name = found.name,
                    region = found.region,
                    latitude = found.latitude,
                    longitude = found.longitude
                )
            ) + cur).take(8)
            repository.preferences.saveFavorites(updated)
        }
    }

    fun onRouteStartChanged(value: String) {
        _routeWeather.value = _routeWeather.value.copy(startQuery = value, errorMessage = null)
    }

    fun onRouteEndChanged(value: String) {
        _routeWeather.value = _routeWeather.value.copy(endQuery = value, errorMessage = null)
    }

    fun swapRouteLocations() {
        val snapName = (_uiState.value as? WeatherUiState.Success)?.snapshot?.location?.name.orEmpty()
        val curStart = _routeWeather.value.startQuery.ifBlank { snapName }
        val curEnd = _routeWeather.value.endQuery
        _routeWeather.value = _routeWeather.value.copy(startQuery = curEnd, endQuery = curStart, errorMessage = null)
        if (curEnd.isNotBlank() && curStart.isNotBlank()) {
            checkRouteWeather()
        }
    }

    fun selectRouteDepartOffset(hours: Int) {
        _routeWeather.value = _routeWeather.value.copy(departOffsetHours = hours)
        if (_routeWeather.value.endQuery.isNotBlank()) {
            checkRouteWeather()
        }
    }

    fun quickCheckRouteTo(destination: String) {
        val snapName = (_uiState.value as? WeatherUiState.Success)?.snapshot?.location?.name.orEmpty()
        val start = _routeWeather.value.startQuery.ifBlank { snapName }
        _routeWeather.value = _routeWeather.value.copy(startQuery = start, endQuery = destination, errorMessage = null)
        checkRouteWeather()
    }

    fun checkRouteWeather() {
        val snapLoc = (_uiState.value as? WeatherUiState.Success)?.snapshot?.location
        val startQ = _routeWeather.value.startQuery.ifBlank { snapLoc?.name.orEmpty() }.trim()
        val endQ = _routeWeather.value.endQuery.trim()
        if (startQ.isBlank() || endQ.isBlank()) {
            _routeWeather.value = _routeWeather.value.copy(
                errorMessage = "Bitte Startort und Zielort für das Strecken-Wetter eingeben."
            )
            return
        }
        routeJob?.cancel()
        _routeWeather.value = _routeWeather.value.copy(
            startQuery = startQ,
            isLoading = true,
            errorMessage = null
        )
        val offset = _routeWeather.value.departOffsetHours
        routeJob = viewModelScope.launch {
            val result = RouteWeatherEngine.computeRouteWeather(
                startQuery = startQ,
                endQuery = endQ,
                departOffsetHours = offset,
                currentLocation = snapLoc,
                favorites = _favoritePlaces.value,
                repository = repository
            )
            result.onSuccess { report ->
                _routeWeather.value = _routeWeather.value.copy(
                    startQuery = report.startName,
                    endQuery = report.endName,
                    isLoading = false,
                    errorMessage = null,
                    report = report
                )
            }.onFailure { err ->
                _routeWeather.value = _routeWeather.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Strecken-Wetter konnte nicht geladen werden."
                )
            }
        }
    }

    fun removeFavoritePlace(place: FavoritePlace) {
        viewModelScope.launch {
            val updated = _favoritePlaces.value.filterNot { it.name.equals(place.name, ignoreCase = true) }
            if (updated.isNotEmpty()) {
                repository.preferences.saveFavorites(updated)
            }
        }
    }

    fun selectFavoritePlace(place: FavoritePlace) {
        viewModelScope.launch {
            repository.preferences.saveManualLocation(
                SavedLocation(
                    name = place.name,
                    region = place.region,
                    latitude = place.latitude,
                    longitude = place.longitude,
                    isGps = false
                )
            )
            loadWeather(isRefresh = false)
        }
    }

    private fun loadRadarData(lat: Double, lon: Double) {
        radarJob?.cancel()
        _radarData.update { it.copy(geoGridPoints = emptyList()) }
        radarJob = viewModelScope.launch {
            val bundle = runCatching { repository.fetchRadarData(lat, lon) }.getOrNull()
            if (bundle != null) {
                _radarData.value = bundle
            }
        }
    }

    fun selectRadarLayer(layer: RadarLayer) {
        _activeRadarLayer.value = layer
        if (_analyticsConsent.value == AnalyticsConsent.ACCEPTED && !_isAdminOwner.value) {
            viewModelScope.launch {
                repository.recordTelemetryHit(TelemetryKeys.RADAR)
            }
        }
    }

    fun acceptFriendsAnalytics() {
        _showConsentCard.value = false
        viewModelScope.launch {
            repository.preferences.setAnalyticsConsent(AnalyticsConsent.ACCEPTED)
            val settings = repository.preferences.getSettings()
            if (settings.isAdminOwner) return@launch
            if (repository.preferences.markFriendV2Counted()) {
                repository.recordTelemetryHit(TelemetryKeys.FRIENDS)
            }
            if (!sessionTelemetrySent) {
                sessionTelemetrySent = true
                repository.recordTelemetryHit(TelemetryKeys.OPENS)
            }
            if (repository.preferences.markInstallCounted()) {
                repository.recordTelemetryHit(TelemetryKeys.INSTALLS)
            }
        }
    }

    fun declineFriendsAnalytics() {
        _showConsentCard.value = false
        viewModelScope.launch {
            repository.preferences.setAnalyticsConsent(AnalyticsConsent.ESSENTIAL)
        }
    }

    fun showPrivacyConsentCard() {
        _showConsentCard.value = true
    }

    fun openAdminSheet() {
        _isAdminSheetVisible.value = true
    }

    fun closeAdminSheet() {
        _isAdminSheetVisible.value = false
    }

    fun onAdminUnlocked() {
        viewModelScope.launch {
            repository.preferences.markAdminOwnerDefaultOn()
            refreshAdminStats()
        }
    }

    fun setAdminOwnerExcluded(excluded: Boolean) {
        viewModelScope.launch {
            repository.preferences.setAdminOwnerExcluded(excluded)
        }
    }

    fun refreshAdminStats() {
        viewModelScope.launch {
            _adminStats.update { it.copy(isLoading = true) }
            val fresh = repository.fetchAdminStats()
            _adminStats.value = fresh
        }
    }

    fun changeAdminPin(newPin: String) {
        viewModelScope.launch {
            repository.preferences.setAdminPin(newPin)
        }
    }

    private suspend fun evaluateAndNotify(snapshot: WeatherSnapshot, settings: WeatherAlertSettings) {
        val hazard = WeatherHazardEvaluator.evaluate(snapshot, settings)
        _upcomingHazard.value = hazard
        if (hazard != null && settings.anyEnabled && !WeatherHazardEvaluator.shouldSuppressForQuietHours(hazard, settings)) {
            val eventKey = WeatherHazardEvaluator.buildDedupeKey(hazard, snapshot.location.name)
            if (settings.lastNotifiedKey != eventKey) {
                repository.preferences.saveAlertSettings(settings.copy(lastNotifiedKey = eventKey))
                notificationDispatcher.sendHazardNotification(
                    title = hazard.title,
                    body = hazard.message,
                    sound = settings.sound
                )
                if (_analyticsConsent.value == AnalyticsConsent.ACCEPTED && !_isAdminOwner.value) {
                    repository.recordTelemetryHit(TelemetryKeys.ALERTS)
                }
            }
        }
    }

    fun openAlertSheet() {
        _hasNotificationPermission.value = notificationDispatcher.hasNotificationPermission()
        _isAlertSheetVisible.value = true
    }

    fun closeAlertSheet() {
        _isAlertSheetVisible.value = false
    }

    fun updateAlertSettings(transform: (WeatherAlertSettings) -> WeatherAlertSettings) {
        viewModelScope.launch {
            val updated = transform(_alertSettings.value)
            _alertSettings.value = updated
            repository.preferences.saveAlertSettings(updated)
            WeatherBackgroundScheduler.syncSchedule(
                context = getApplication(),
                settings = updated,
                hasNotificationPermission = _hasNotificationPermission.value
            )
        }
    }

    fun previewAlertSound(sound: WeatherAlertSound) {
        viewModelScope.launch {
            AlertSoundSynthesizer.play(sound)
        }
    }

    fun sendTestAlert() {
        viewModelScope.launch {
            val currentSettings = _alertSettings.value
            val place = (_uiState.value as? WeatherUiState.Success)?.snapshot?.location?.name
                ?: "deinem Standort"
            val leadLabel = if (currentSettings.leadMinutes < 60) {
                "${currentSettings.leadMinutes} Min."
            } else {
                "${currentSettings.leadMinutes / 60} Std."
            }
            notificationDispatcher.sendHazardNotification(
                title = "Test-Alarm: WetterBlick",
                body = "So warnt dich dein Signal (${currentSettings.sound.label}) $leadLabel vor Regen, Schnee oder Glatteis in $place.",
                sound = currentSettings.sound,
                notificationId = 4099
            )
        }
    }

    fun toggleTemperatureUnit() {
        viewModelScope.launch {
            repository.preferences.setUseFahrenheit(!_useFahrenheit.value)
        }
    }

    fun openSettingsSheet() {
        _isSettingsSheetVisible.value = true
    }

    fun closeSettingsSheet() {
        _isSettingsSheetVisible.value = false
    }

    fun updateViewSettings(transform: (ViewDisplaySettings) -> ViewDisplaySettings) {
        val next = transform(_viewSettings.value)
        _viewSettings.value = next
        viewModelScope.launch {
            repository.preferences.saveViewDisplaySettings(next)
        }
    }

    fun applyCompactViewPreset() {
        updateViewSettings { it.copy(proExpanded = false, detailsExpanded = false) }
    }

    fun applyFullViewPreset() {
        updateViewSettings {
            ViewDisplaySettings(
                proExpanded = true,
                detailsExpanded = true,
                showRoute = true,
                showFavorites = true,
                showDryWindow = true,
                showIceBio = true,
                showConfidence = true,
                showAirQuality = true,
                showSkyHistory = true,
                showDetails = true
            )
        }
    }

    fun toggleExpandAllSections() {
        val current = _viewSettings.value
        val openNow = !((current.activeProCount == 0 || current.proExpanded) &&
            (!current.showDetails || current.detailsExpanded))
        updateViewSettings {
            it.copy(proExpanded = openNow, detailsExpanded = openNow)
        }
    }

    fun openSearch() {
        _searchState.update { it.copy(isVisible = true) }
    }

    fun closeSearch() {
        searchJob?.cancel()
        _searchState.value = SearchUiState(isVisible = false)
    }

    fun onSearchQueryChanged(query: String) {
        _searchState.update { it.copy(query = query) }
        searchJob?.cancel()

        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _searchState.update {
                it.copy(isSearching = false, results = emptyList(), hasSearched = false)
            }
            return
        }

        searchJob = viewModelScope.launch {
            _searchState.update { it.copy(isSearching = true) }
            delay(320L)
            val results = runCatching { repository.searchCities(trimmed) }.getOrDefault(emptyList())
            _searchState.update {
                it.copy(
                    isSearching = false,
                    results = results,
                    hasSearched = true
                )
            }
        }
    }

    fun selectManualLocation(result: LocationSearchResult) {
        viewModelScope.launch {
            val saved = SavedLocation(
                name = result.name,
                region = result.region,
                latitude = result.latitude,
                longitude = result.longitude,
                isGps = false
            )
            repository.preferences.saveManualLocation(saved)
            closeSearch()
            loadWeather(isRefresh = false)
        }
    }

    fun useGpsLocation(onRequestPermission: () -> Unit) {
        closeSearch()
        if (!repository.hasLocationPermission()) {
            onRequestPermission()
            return
        }
        viewModelScope.launch {
            repository.preferences.clearManualLocation()
            loadWeather(isRefresh = false)
        }
    }
}
