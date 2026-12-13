package com.example.ui

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.alerts.AlertSoundSynthesizer
import com.example.alerts.WeatherHazardEvaluator
import com.example.alerts.WeatherNotificationDispatcher
import com.example.data.local.WeatherPreferences
import com.example.data.location.LocationTracker
import com.example.data.model.LocationSearchResult
import com.example.data.model.SavedLocation
import com.example.data.model.UpcomingHazard
import com.example.data.model.WeatherAlertSettings
import com.example.data.model.WeatherAlertSound
import com.example.data.model.WeatherSnapshot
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

    private var searchJob: Job? = null
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            repository.preferences.settingsFlow.collect { settings ->
                _useFahrenheit.value = settings.useFahrenheit
                _alertSettings.value = settings.alertSettings
                val currentSnap = (_uiState.value as? WeatherUiState.Success)?.snapshot
                if (currentSnap != null) {
                    _upcomingHazard.value = WeatherHazardEvaluator.evaluate(currentSnap, settings.alertSettings)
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
        _hasNotificationPermission.value = granted || notificationDispatcher.hasNotificationPermission()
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

    private suspend fun evaluateAndNotify(snapshot: WeatherSnapshot, settings: WeatherAlertSettings) {
        val hazard = WeatherHazardEvaluator.evaluate(snapshot, settings)
        _upcomingHazard.value = hazard
        if (hazard != null && settings.anyEnabled) {
            val hourKey = SimpleDateFormat("yyyyMMddHH", Locale.US).format(Date())
            val eventKey = "${hazard.type.name}_${snapshot.location.name}_$hourKey"
            if (settings.lastNotifiedKey != eventKey) {
                repository.preferences.saveAlertSettings(settings.copy(lastNotifiedKey = eventKey))
                notificationDispatcher.sendHazardNotification(
                    title = hazard.title,
                    body = hazard.message,
                    sound = settings.sound
                )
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
