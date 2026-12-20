package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.model.FavoritePlace
import com.example.data.model.FavoritePlaceWeather
import com.example.data.model.RadarDataBundle
import com.example.data.model.RadarLayer
import com.example.data.model.RouteWeatherUiState
import com.example.data.model.UpcomingHazard
import com.example.data.model.ViewDisplaySettings
import com.example.data.model.WeatherAtmosphere
import com.example.data.model.WeatherProInsights
import com.example.data.model.WeatherSnapshot
import com.example.data.model.WetterBlickTab
import com.example.ui.components.AdminAnalyticsSheet
import com.example.ui.components.DailyForecastCard
import com.example.ui.components.DisplaySettingsSheet
import com.example.ui.components.FriendsFooterRow
import com.example.ui.components.FriendsPrivacyConsentCard
import com.example.ui.components.GlassWeatherCard
import com.example.ui.components.HourlyTemperatureSplineCard
import com.example.ui.components.HumidityWaveCard
import com.example.ui.components.LiveRadarCard
import com.example.ui.components.LocationSearchSheet
import com.example.ui.components.ModelsDetailSuiteSection
import com.example.ui.components.PressureAndCloudsRow
import com.example.ui.components.PushOnboardingBanner
import com.example.ui.components.SunArcCard
import com.example.ui.components.TodayDecisionStrip
import com.example.ui.components.TravelSuiteSection
import com.example.ui.components.UpcomingHazardBanner
import com.example.ui.components.UvIndexGaugeCard
import com.example.ui.components.WeatherAlertSheet
import com.example.ui.components.WeatherHeroCard
import com.example.ui.components.WindCompassCard
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.LocalAtmosphereColors
import com.example.ui.theme.MistSilver
import com.example.ui.theme.RainAqua
import com.example.ui.theme.SkyObsidian
import com.example.ui.theme.SunGold
import com.example.ui.theme.WetterBlickTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherAppRoot(viewModel: WeatherViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val useFahrenheit by viewModel.useFahrenheit.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val alertSettings by viewModel.alertSettings.collectAsStateWithLifecycle()
    val upcomingHazard by viewModel.upcomingHazard.collectAsStateWithLifecycle()
    val isAlertSheetVisible by viewModel.isAlertSheetVisible.collectAsStateWithLifecycle()
    val hasNotificationPermission by viewModel.hasNotificationPermission.collectAsStateWithLifecycle()
    val pushBannerDismissed by viewModel.pushBannerDismissed.collectAsStateWithLifecycle()
    val radarData by viewModel.radarData.collectAsStateWithLifecycle()
    val activeRadarLayer by viewModel.activeRadarLayer.collectAsStateWithLifecycle()
    val analyticsConsent by viewModel.analyticsConsent.collectAsStateWithLifecycle()
    val showConsentCard by viewModel.showConsentCard.collectAsStateWithLifecycle()
    val friendDeviceId by viewModel.friendDeviceId.collectAsStateWithLifecycle()
    val localOpenCount by viewModel.localOpenCount.collectAsStateWithLifecycle()
    val adminPin by viewModel.adminPin.collectAsStateWithLifecycle()
    val isAdminSheetVisible by viewModel.isAdminSheetVisible.collectAsStateWithLifecycle()
    val adminStats by viewModel.adminStats.collectAsStateWithLifecycle()
    val isAdminOwner by viewModel.isAdminOwner.collectAsStateWithLifecycle()
    val proInsights by viewModel.proInsights.collectAsStateWithLifecycle()
    val favoritePlaces by viewModel.favoritePlaces.collectAsStateWithLifecycle()
    val favoritesWeather by viewModel.favoritesWeather.collectAsStateWithLifecycle()
    val routeWeather by viewModel.routeWeather.collectAsStateWithLifecycle()
    val viewSettings by viewModel.viewSettings.collectAsStateWithLifecycle()
    val isSettingsSheetVisible by viewModel.isSettingsSheetVisible.collectAsStateWithLifecycle()

    val locationPermissions = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.any { it }
        viewModel.onPermissionResult(granted)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }

    var selectedTab by rememberSaveable { mutableStateOf(WetterBlickTab.WEATHER) }
    BackHandler(enabled = selectedTab != WetterBlickTab.WEATHER && !searchState.isVisible && !isAlertSheetVisible && !isAdminSheetVisible && !isSettingsSheetVisible) {
        selectedTab = WetterBlickTab.WEATHER
    }

    val successSnapshot = (uiState as? WeatherUiState.Success)?.snapshot
    val currentAtmosphere = successSnapshot?.atmosphere ?: WeatherAtmosphere.SUNNY

    WetterBlickTheme(atmosphere = currentAtmosphere) {
        val atmosphereColors = LocalAtmosphereColors.current

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                atmosphereColors.backgroundTop,
                                atmosphereColors.backgroundMid,
                                atmosphereColors.backgroundBottom
                            )
                        )
                    )
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    TopAtmosphericBar(
                        useFahrenheit = useFahrenheit,
                        showRefresh = uiState is WeatherUiState.Success,
                        regionalBadgeLabel = successSnapshot?.regionalBadgeLabel,
                        isRegionalHighRes = successSnapshot != null && (successSnapshot.isGeoSphereActive || successSnapshot.isInsideGermany),
                        alertsActive = alertSettings.anyEnabled,
                        hasHazardWarning = upcomingHazard != null,
                        onOpenSettings = viewModel::openSettingsSheet,
                        onToggleUnit = viewModel::toggleTemperatureUnit,
                        onOpenAlerts = viewModel::openAlertSheet,
                        onOpenSearch = viewModel::openSearch,
                        onRefresh = { viewModel.loadWeather(isRefresh = true) }
                    )

                    when (val state = uiState) {
                        is WeatherUiState.Loading -> {
                            LoadingStateView()
                        }
                        is WeatherUiState.NeedsLocationPermission -> {
                            PermissionOnboardingView(
                                onEnableLocation = {
                                    permissionLauncher.launch(locationPermissions)
                                },
                                onChooseCity = viewModel::openSearch
                            )
                        }
                        is WeatherUiState.Error -> {
                            ErrorStateView(
                                messageRes = state.messageRes,
                                onRetry = { viewModel.loadWeather(isRefresh = false) },
                                onChooseCity = viewModel::openSearch
                            )
                        }
                        is WeatherUiState.Success -> {
                            PullToRefreshBox(
                                isRefreshing = state.isRefreshing,
                                onRefresh = { viewModel.loadWeather(isRefresh = true) },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                WeatherDashboardContent(
                                    snapshot = state.snapshot,
                                    selectedTab = selectedTab,
                                    onSelectTab = { selectedTab = it },
                                    upcomingHazard = upcomingHazard,
                                    useFahrenheit = useFahrenheit,
                                    radarData = radarData,
                                    activeRadarLayer = activeRadarLayer,
                                    showConsentCard = showConsentCard,
                                    showPushOnboardingBanner = !hasNotificationPermission && !pushBannerDismissed,
                                    proInsights = proInsights,
                                    favoritePlaces = favoritePlaces,
                                    favoritesWeather = favoritesWeather,
                                    routeWeather = routeWeather,
                                    viewSettings = viewSettings,
                                    onSelectRadarLayer = viewModel::selectRadarLayer,
                                    onAcceptConsent = viewModel::acceptFriendsAnalytics,
                                    onDeclineConsent = viewModel::declineFriendsAnalytics,
                                    onEnablePush = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            viewModel.onNotificationPermissionResult(true)
                                        }
                                    },
                                    onDismissPushBanner = viewModel::dismissPushBanner,
                                    onOpenPrivacyNotice = viewModel::showPrivacyConsentCard,
                                    onOpenAdmin = viewModel::openAdminSheet,
                                    onOpenAlerts = viewModel::openAlertSheet,
                                    onToggleCurrentFavorite = viewModel::toggleCurrentLocationFavorite,
                                    onAddFavoriteByQuery = viewModel::addFavoriteByQuery,
                                    onSelectFavorite = { place ->
                                        viewModel.selectFavoritePlace(place)
                                        selectedTab = WetterBlickTab.WEATHER
                                    },
                                    onRemoveFavorite = viewModel::removeFavoritePlace,
                                    onRouteStartChange = viewModel::onRouteStartChanged,
                                    onRouteEndChange = viewModel::onRouteEndChanged,
                                    onSwapRoute = viewModel::swapRouteLocations,
                                    onSelectRouteDepartOffset = viewModel::selectRouteDepartOffset,
                                    onQuickCheckRouteTo = viewModel::quickCheckRouteTo,
                                    onCheckRouteWeather = viewModel::checkRouteWeather
                                )
                            }
                        }
                    }
                }

                if (searchState.isVisible) {
                    LocationSearchSheet(
                        searchState = searchState,
                        onQueryChange = viewModel::onSearchQueryChanged,
                        onSelectResult = viewModel::selectManualLocation,
                        onUseCurrentLocation = {
                            viewModel.useGpsLocation {
                                permissionLauncher.launch(locationPermissions)
                            }
                        },
                        onDismiss = viewModel::closeSearch
                    )
                }

                if (isAlertSheetVisible) {
                    WeatherAlertSheet(
                        settings = alertSettings,
                        hasNotificationPermission = hasNotificationPermission,
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.onNotificationPermissionResult(true)
                            }
                        },
                        onToggleRain = { viewModel.updateAlertSettings { it.copy(rainEnabled = !it.rainEnabled) } },
                        onToggleSnow = { viewModel.updateAlertSettings { it.copy(snowEnabled = !it.snowEnabled) } },
                        onToggleBlackIce = { viewModel.updateAlertSettings { it.copy(blackIceEnabled = !it.blackIceEnabled) } },
                        onToggleStorm = { viewModel.updateAlertSettings { it.copy(stormEnabled = !it.stormEnabled) } },
                        onToggleMorningBriefing = { viewModel.updateAlertSettings { it.copy(morningBriefingEnabled = !it.morningBriefingEnabled) } },
                        onToggleBackgroundCheck = { viewModel.updateAlertSettings { it.copy(backgroundCheckEnabled = !it.backgroundCheckEnabled) } },
                        onSelectCheckInterval = { mins -> viewModel.updateAlertSettings { it.copy(checkIntervalMinutes = mins) } },
                        onToggleQuietHours = { viewModel.updateAlertSettings { it.copy(quietHoursEnabled = !it.quietHoursEnabled) } },
                        onSelectLeadMinutes = { mins -> viewModel.updateAlertSettings { it.copy(leadMinutes = mins) } },
                        onSelectThreshold = { pct -> viewModel.updateAlertSettings { it.copy(thresholdPercent = pct) } },
                        onSelectSound = { snd ->
                            viewModel.updateAlertSettings { it.copy(sound = snd) }
                            viewModel.previewAlertSound(snd)
                        },
                        onPreviewSound = viewModel::previewAlertSound,
                        onSendTestAlert = {
                            if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            viewModel.sendTestAlert()
                        },
                        onRunBackgroundCheckNow = viewModel::triggerBackgroundCheckNow,
                        onDismiss = viewModel::closeAlertSheet
                    )
                }

                if (isAdminSheetVisible) {
                    AdminAnalyticsSheet(
                        expectedPin = adminPin,
                        stats = adminStats,
                        localOpenCount = localOpenCount,
                        consent = analyticsConsent,
                        friendDeviceId = friendDeviceId,
                        regionalSourceLabel = successSnapshot?.regionalSourceLabel ?: "GeoSphere AT & DWD / Europa HD",
                        isAdminOwner = isAdminOwner,
                        onAdminUnlocked = viewModel::onAdminUnlocked,
                        onToggleAdminOwnerExcluded = viewModel::setAdminOwnerExcluded,
                        onRefreshStats = viewModel::refreshAdminStats,
                        onChangePin = viewModel::changeAdminPin,
                        onDismiss = viewModel::closeAdminSheet
                    )
                }

                if (isSettingsSheetVisible) {
                    DisplaySettingsSheet(
                        settings = viewSettings,
                        useFahrenheit = useFahrenheit,
                        onSelectCompactPreset = viewModel::applyCompactViewPreset,
                        onSelectFullPreset = viewModel::applyFullViewPreset,
                        onUpdateSettings = viewModel::updateViewSettings,
                        onOpenAlerts = viewModel::openAlertSheet,
                        onToggleUnit = viewModel::toggleTemperatureUnit,
                        onDismiss = viewModel::closeSettingsSheet
                    )
                }
            }
        }
    }
}

@Composable
private fun TopAtmosphericBar(
    useFahrenheit: Boolean,
    showRefresh: Boolean,
    regionalBadgeLabel: String?,
    isRegionalHighRes: Boolean,
    alertsActive: Boolean,
    hasHazardWarning: Boolean,
    onOpenSettings: () -> Unit,
    onToggleUnit: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenSearch: () -> Unit,
    onRefresh: () -> Unit
) {
    val atmosphere = LocalAtmosphereColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = FrostWhite
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0x26FFFFFF),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MistSilver,
                        modifier = Modifier
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                            .testTag("header_version_tag")
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (isRegionalHighRes) Color(0xFF7DD3FC) else AuroraMint,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = regionalBadgeLabel ?: stringResource(R.string.privacy_badge),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isRegionalHighRes) Color(0xFFBAE6FD) else MistSilver
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Prominent Settings button (unmistakably visible in header)
            Surface(
                shape = CircleShape,
                color = RainAqua.copy(alpha = 0.28f),
                border = BorderStroke(1.2.dp, RainAqua.copy(alpha = 0.72f))
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("open_settings_header_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        tint = SunGold
                    )
                }
            }

            // Weather alerts bell button
            Surface(
                shape = CircleShape,
                color = if (hasHazardWarning) Color(0x44FFB547) else Color(0x28FFFFFF),
                border = BorderStroke(
                    1.dp,
                    if (hasHazardWarning) SunGold else if (alertsActive) AuroraMint.copy(alpha = 0.6f) else GlassBorder
                )
            ) {
                IconButton(
                    onClick = onOpenAlerts,
                    modifier = Modifier.testTag("open_alerts_button")
                ) {
                    Icon(
                        imageVector = if (alertsActive) {
                            Icons.Rounded.NotificationsActive
                        } else {
                            Icons.Rounded.NotificationsNone
                        },
                        contentDescription = stringResource(R.string.cd_open_alerts),
                        tint = if (hasHazardWarning) SunGold else if (alertsActive) AuroraMint else FrostWhite
                    )
                }
            }

            // °C / °F toggle pill
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onToggleUnit)
                    .testTag("unit_toggle_button"),
                shape = CircleShape,
                color = Color(0x28FFFFFF),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (useFahrenheit) {
                            stringResource(R.string.unit_fahrenheit)
                        } else {
                            stringResource(R.string.unit_celsius)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = atmosphere.accentPrimary
                    )
                }
            }

            // Search city icon button
            Surface(
                shape = CircleShape,
                color = Color(0x28FFFFFF),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("search_location_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.cd_search_location),
                        tint = FrostWhite
                    )
                }
            }

            AnimatedVisibility(
                visible = showRefresh,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0x28FFFFFF),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_weather_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh_weather),
                            tint = FrostWhite
                        )
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: WetterBlickTab) = when (tab) {
    WetterBlickTab.WEATHER -> Icons.Rounded.WbSunny
    WetterBlickTab.RADAR -> Icons.Rounded.Map
    WetterBlickTab.TRAVEL -> Icons.Rounded.DirectionsCar
    WetterBlickTab.MODELS -> Icons.Rounded.QueryStats
}

@Composable
private fun WeatherDashboardContent(
    snapshot: WeatherSnapshot,
    selectedTab: WetterBlickTab,
    onSelectTab: (WetterBlickTab) -> Unit,
    upcomingHazard: UpcomingHazard?,
    useFahrenheit: Boolean,
    radarData: RadarDataBundle,
    activeRadarLayer: RadarLayer,
    showConsentCard: Boolean,
    showPushOnboardingBanner: Boolean,
    proInsights: WeatherProInsights?,
    favoritePlaces: List<FavoritePlace>,
    favoritesWeather: List<FavoritePlaceWeather>,
    routeWeather: RouteWeatherUiState,
    viewSettings: ViewDisplaySettings,
    onSelectRadarLayer: (RadarLayer) -> Unit,
    onAcceptConsent: () -> Unit,
    onDeclineConsent: () -> Unit,
    onEnablePush: () -> Unit,
    onDismissPushBanner: () -> Unit,
    onOpenPrivacyNotice: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenAlerts: () -> Unit,
    onToggleCurrentFavorite: () -> Unit,
    onAddFavoriteByQuery: (String) -> Unit,
    onSelectFavorite: (FavoritePlace) -> Unit,
    onRemoveFavorite: (FavoritePlace) -> Unit,
    onRouteStartChange: (String) -> Unit,
    onRouteEndChange: (String) -> Unit,
    onSwapRoute: () -> Unit,
    onSelectRouteDepartOffset: (Int) -> Unit,
    onQuickCheckRouteTo: (String) -> Unit,
    onCheckRouteWeather: () -> Unit
) {
    val atmosphere = LocalAtmosphereColors.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = Color(0x88071124),
                    contentColor = FrostWhite,
                    modifier = Modifier
                        .fillMaxHeight()
                        .navigationBarsPadding()
                        .testTag("main_navigation_rail")
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    WetterBlickTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = tabIcon(tab),
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = SkyObsidian,
                                selectedTextColor = atmosphere.accentPrimary,
                                indicatorColor = atmosphere.accentPrimary,
                                unselectedIconColor = MistSilver,
                                unselectedTextColor = MistSilver
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(top = 6.dp, bottom = 28.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    TabBodyContent(
                        isWide = true,
                        selectedTab = selectedTab,
                        snapshot = snapshot,
                        upcomingHazard = upcomingHazard,
                        useFahrenheit = useFahrenheit,
                        radarData = radarData,
                        activeRadarLayer = activeRadarLayer,
                        showConsentCard = showConsentCard,
                        showPushOnboardingBanner = showPushOnboardingBanner,
                        proInsights = proInsights,
                        favoritePlaces = favoritePlaces,
                        favoritesWeather = favoritesWeather,
                        routeWeather = routeWeather,
                        viewSettings = viewSettings,
                        onSelectTab = onSelectTab,
                        onSelectRadarLayer = onSelectRadarLayer,
                        onAcceptConsent = onAcceptConsent,
                        onDeclineConsent = onDeclineConsent,
                        onEnablePush = onEnablePush,
                        onDismissPushBanner = onDismissPushBanner,
                        onOpenPrivacyNotice = onOpenPrivacyNotice,
                        onOpenAdmin = onOpenAdmin,
                        onOpenAlerts = onOpenAlerts,
                        onToggleCurrentFavorite = onToggleCurrentFavorite,
                        onAddFavoriteByQuery = onAddFavoriteByQuery,
                        onSelectFavorite = onSelectFavorite,
                        onRemoveFavorite = onRemoveFavorite,
                        onRouteStartChange = onRouteStartChange,
                        onRouteEndChange = onRouteEndChange,
                        onSwapRoute = onSwapRoute,
                        onSelectRouteDepartOffset = onSelectRouteDepartOffset,
                        onQuickCheckRouteTo = onQuickCheckRouteTo,
                        onCheckRouteWeather = onCheckRouteWeather
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 6.dp, bottom = 20.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    TabBodyContent(
                        isWide = false,
                        selectedTab = selectedTab,
                        snapshot = snapshot,
                        upcomingHazard = upcomingHazard,
                        useFahrenheit = useFahrenheit,
                        radarData = radarData,
                        activeRadarLayer = activeRadarLayer,
                        showConsentCard = showConsentCard,
                        showPushOnboardingBanner = showPushOnboardingBanner,
                        proInsights = proInsights,
                        favoritePlaces = favoritePlaces,
                        favoritesWeather = favoritesWeather,
                        routeWeather = routeWeather,
                        viewSettings = viewSettings,
                        onSelectTab = onSelectTab,
                        onSelectRadarLayer = onSelectRadarLayer,
                        onAcceptConsent = onAcceptConsent,
                        onDeclineConsent = onDeclineConsent,
                        onEnablePush = onEnablePush,
                        onDismissPushBanner = onDismissPushBanner,
                        onOpenPrivacyNotice = onOpenPrivacyNotice,
                        onOpenAdmin = onOpenAdmin,
                        onOpenAlerts = onOpenAlerts,
                        onToggleCurrentFavorite = onToggleCurrentFavorite,
                        onAddFavoriteByQuery = onAddFavoriteByQuery,
                        onSelectFavorite = onSelectFavorite,
                        onRemoveFavorite = onRemoveFavorite,
                        onRouteStartChange = onRouteStartChange,
                        onRouteEndChange = onRouteEndChange,
                        onSwapRoute = onSwapRoute,
                        onSelectRouteDepartOffset = onSelectRouteDepartOffset,
                        onQuickCheckRouteTo = onQuickCheckRouteTo,
                        onCheckRouteWeather = onCheckRouteWeather
                    )
                }

                NavigationBar(
                    containerColor = Color(0xEB071124),
                    contentColor = FrostWhite,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("main_bottom_navigation")
                ) {
                    WetterBlickTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = tabIcon(tab),
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = SkyObsidian,
                                selectedTextColor = atmosphere.accentPrimary,
                                indicatorColor = atmosphere.accentPrimary,
                                unselectedIconColor = MistSilver,
                                unselectedTextColor = MistSilver
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabBodyContent(
    isWide: Boolean,
    selectedTab: WetterBlickTab,
    snapshot: WeatherSnapshot,
    upcomingHazard: UpcomingHazard?,
    useFahrenheit: Boolean,
    radarData: RadarDataBundle,
    activeRadarLayer: RadarLayer,
    showConsentCard: Boolean,
    showPushOnboardingBanner: Boolean,
    proInsights: WeatherProInsights?,
    favoritePlaces: List<FavoritePlace>,
    favoritesWeather: List<FavoritePlaceWeather>,
    routeWeather: RouteWeatherUiState,
    viewSettings: ViewDisplaySettings,
    onSelectTab: (WetterBlickTab) -> Unit,
    onSelectRadarLayer: (RadarLayer) -> Unit,
    onAcceptConsent: () -> Unit,
    onDeclineConsent: () -> Unit,
    onEnablePush: () -> Unit,
    onDismissPushBanner: () -> Unit,
    onOpenPrivacyNotice: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenAlerts: () -> Unit,
    onToggleCurrentFavorite: () -> Unit,
    onAddFavoriteByQuery: (String) -> Unit,
    onSelectFavorite: (FavoritePlace) -> Unit,
    onRemoveFavorite: (FavoritePlace) -> Unit,
    onRouteStartChange: (String) -> Unit,
    onRouteEndChange: (String) -> Unit,
    onSwapRoute: () -> Unit,
    onSelectRouteDepartOffset: (Int) -> Unit,
    onQuickCheckRouteTo: (String) -> Unit,
    onCheckRouteWeather: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = if (isWide) 1060.dp else 600.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        when (selectedTab) {
            WetterBlickTab.WEATHER -> {
                if (showConsentCard) {
                    FriendsPrivacyConsentCard(
                        onAccept = onAcceptConsent,
                        onEssentialOnly = onDeclineConsent
                    )
                }
                if (showPushOnboardingBanner) {
                    PushOnboardingBanner(
                        onEnablePush = onEnablePush,
                        onDismiss = onDismissPushBanner
                    )
                }
                if (upcomingHazard != null) {
                    UpcomingHazardBanner(
                        hazard = upcomingHazard,
                        onOpenSettings = onOpenAlerts
                    )
                }

                // Compact "Heute wichtig" quick-answer chips (Schirm · Eis · Trockene Lücke)
                TodayDecisionStrip(
                    snapshot = snapshot,
                    insights = proInsights,
                    onJumpToModels = { onSelectTab(WetterBlickTab.MODELS) },
                    onJumpToRadar = { onSelectTab(WetterBlickTab.RADAR) }
                )

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        WeatherHeroCard(
                            snapshot = snapshot,
                            useFahrenheit = useFahrenheit,
                            modifier = Modifier.weight(1f)
                        )
                        HourlyTemperatureSplineCard(
                            hourly = snapshot.hourlyForecast,
                            useFahrenheit = useFahrenheit,
                            modifier = Modifier.weight(1.05f)
                        )
                    }
                    DailyForecastCard(
                        daily = snapshot.dailyForecast,
                        currentTempC = snapshot.currentTempC,
                        useFahrenheit = useFahrenheit
                    )
                } else {
                    WeatherHeroCard(snapshot = snapshot, useFahrenheit = useFahrenheit)
                    HourlyTemperatureSplineCard(
                        hourly = snapshot.hourlyForecast,
                        useFahrenheit = useFahrenheit
                    )
                    DailyForecastCard(
                        daily = snapshot.dailyForecast,
                        currentTempC = snapshot.currentTempC,
                        useFahrenheit = useFahrenheit
                    )
                }

                FriendsFooterRow(
                    onOpenPrivacyNotice = onOpenPrivacyNotice,
                    onOpenAdmin = onOpenAdmin
                )
            }

            WetterBlickTab.RADAR -> {
                if (upcomingHazard != null) {
                    UpcomingHazardBanner(
                        hazard = upcomingHazard,
                        onOpenSettings = onOpenAlerts
                    )
                }
                LiveRadarCard(
                    snapshot = snapshot,
                    radarData = radarData,
                    activeLayer = activeRadarLayer,
                    useFahrenheit = useFahrenheit,
                    onSelectLayer = onSelectRadarLayer
                )
                PressureAndCloudsRow(
                    pressureHpa = snapshot.pressureHpa,
                    cloudCoverPercent = snapshot.cloudCoverPercent
                )
            }

            WetterBlickTab.TRAVEL -> {
                TravelSuiteSection(
                    currentLocationName = snapshot.location.name,
                    favoritePlaces = favoritePlaces,
                    favoritesWeather = favoritesWeather,
                    routeWeather = routeWeather,
                    useFahrenheit = useFahrenheit,
                    viewSettings = viewSettings,
                    onToggleCurrentFavorite = onToggleCurrentFavorite,
                    onAddFavoriteByQuery = onAddFavoriteByQuery,
                    onSelectFavorite = onSelectFavorite,
                    onRemoveFavorite = onRemoveFavorite,
                    onRouteStartChange = onRouteStartChange,
                    onRouteEndChange = onRouteEndChange,
                    onSwapRoute = onSwapRoute,
                    onSelectRouteDepartOffset = onSelectRouteDepartOffset,
                    onQuickCheckRouteTo = onQuickCheckRouteTo,
                    onCheckRouteWeather = onCheckRouteWeather
                )
            }

            WetterBlickTab.MODELS -> {
                ModelsDetailSuiteSection(
                    insights = proInsights,
                    useFahrenheit = useFahrenheit,
                    viewSettings = viewSettings
                )
                if (viewSettings.showDetails) {
                    GraphicsGridSection(snapshot = snapshot)
                }
            }
        }
    }
}

@Composable
private fun GraphicsGridSection(snapshot: WeatherSnapshot) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WindCompassCard(
                windSpeedKmh = snapshot.windSpeedKmh,
                windGustsKmh = snapshot.windGustsKmh,
                windDirectionDeg = snapshot.windDirectionDeg,
                modifier = Modifier.weight(1f)
            )
            SunArcCard(
                sunriseLabel = snapshot.sunriseLabel,
                sunsetLabel = snapshot.sunsetLabel,
                sunProgress = snapshot.sunProgress,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UvIndexGaugeCard(
                uvIndex = snapshot.currentUvIndex,
                modifier = Modifier.weight(1f)
            )
            HumidityWaveCard(
                humidityPercent = snapshot.humidityPercent,
                precipitationMm = snapshot.precipitationMm,
                modifier = Modifier.weight(1f)
            )
        }

        PressureAndCloudsRow(
            pressureHpa = snapshot.pressureHpa,
            cloudCoverPercent = snapshot.cloudCoverPercent
        )
    }
}

@Composable
private fun LoadingStateView() {
    val atmosphere = LocalAtmosphereColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(
                color = atmosphere.accentPrimary,
                strokeWidth = 3.5.dp,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = stringResource(R.string.loading_weather),
                style = MaterialTheme.typography.bodyLarge,
                color = MistSilver
            )
        }
    }
}

@Composable
private fun PermissionOnboardingView(
    onEnableLocation: () -> Unit,
    onChooseCity: () -> Unit
) {
    val atmosphere = LocalAtmosphereColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassWeatherCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_weather_sunny_1797153544545),
                        contentDescription = stringResource(R.string.cd_weather_scene),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xDD112039))
                                )
                            )
                    )
                }

                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.permission_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = FrostWhite,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.permission_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MistSilver,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = onEnableLocation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("enable_location_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = atmosphere.accentPrimary,
                            contentColor = SkyObsidian
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.action_enable_location),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = onChooseCity,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("choose_city_manually_button"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FrostWhite)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.action_search_city),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorStateView(
    messageRes: Int,
    onRetry: () -> Unit,
    onChooseCity: () -> Unit
) {
    val atmosphere = LocalAtmosphereColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassWeatherCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_weather_cloudy_1797153544333),
                        contentDescription = stringResource(R.string.cd_weather_scene),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Text(
                    text = stringResource(messageRes),
                    style = MaterialTheme.typography.bodyLarge,
                    color = FrostWhite,
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("retry_weather_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = atmosphere.accentPrimary,
                        contentColor = SkyObsidian
                    )
                ) {
                    Text(
                        text = stringResource(R.string.action_retry),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onChooseCity,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("error_choose_city_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FrostWhite)
                ) {
                    Text(
                        text = stringResource(R.string.action_search_city),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
