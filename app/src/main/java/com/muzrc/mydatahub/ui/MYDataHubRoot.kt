package com.muzrc.mydatahub.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.muzrc.mydatahub.core.cache.LocalCacheManager
import com.muzrc.mydatahub.core.i18n.LocalAppStrings
import com.muzrc.mydatahub.core.location.DeviceLocationHelper
import com.muzrc.mydatahub.core.location.LocationDetectResult
import com.muzrc.mydatahub.core.notifications.AppNotificationHelper
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.core.preferences.UserPreferencesRepository
import com.muzrc.mydatahub.core.registry.CategoryRegistry
import com.muzrc.mydatahub.core.sync.DataSyncScheduler
import com.muzrc.mydatahub.core.updater.ApkInstallerHelper
import com.muzrc.mydatahub.core.updater.RemoteVersionInfo
import com.muzrc.mydatahub.core.updater.UpdateChecker
import com.muzrc.mydatahub.core.updater.UpdateDownloadService
import com.muzrc.mydatahub.core.updater.UpdateStateHolder
import com.muzrc.mydatahub.core.updater.UpdateUiState
import com.muzrc.mydatahub.data.demography.DemographyRepository
import com.muzrc.mydatahub.data.digital.ScienceDigitalRepository
import com.muzrc.mydatahub.data.economy.EconomyRepository
import com.muzrc.mydatahub.data.environment.EnvironmentRepository
import com.muzrc.mydatahub.data.flood.FloodRepository
import com.muzrc.mydatahub.data.fuel.FuelPriceBundle
import com.muzrc.mydatahub.data.fuel.FuelRepository
import com.muzrc.mydatahub.data.pricecatcher.PriceCatcherRepository
import com.muzrc.mydatahub.data.safety.PublicSafetyRepository
import com.muzrc.mydatahub.data.social.HealthEducationRepository
import com.muzrc.mydatahub.data.transit.TransitRepository
import com.muzrc.mydatahub.data.vehicles.VehiclesRepository
import com.muzrc.mydatahub.data.weather.WeatherBundle
import com.muzrc.mydatahub.data.weather.WeatherRepository
import com.muzrc.mydatahub.ui.components.FloatingUpdateBanner
import com.muzrc.mydatahub.ui.components.LocationPickerDialog
import com.muzrc.mydatahub.ui.screens.CategoriesScreen
import com.muzrc.mydatahub.ui.screens.CategoryPlaceholderScreen
import com.muzrc.mydatahub.ui.screens.DashboardScreen
import com.muzrc.mydatahub.ui.screens.DemographyScreen
import com.muzrc.mydatahub.ui.screens.EconomyFinanceScreen
import com.muzrc.mydatahub.ui.screens.EnvironmentUtilitiesScreen
import com.muzrc.mydatahub.ui.screens.FloodPpsScreen
import com.muzrc.mydatahub.ui.screens.FuelPriceScreen
import com.muzrc.mydatahub.ui.screens.HealthEducationScreen
import com.muzrc.mydatahub.ui.screens.InfoScreen
import com.muzrc.mydatahub.ui.screens.PublicSafetyScreen
import com.muzrc.mydatahub.ui.screens.ScienceDigitalScreen
import com.muzrc.mydatahub.ui.screens.SettingsScreen
import com.muzrc.mydatahub.ui.screens.TransitGtfsScreen
import com.muzrc.mydatahub.ui.screens.VehiclesTransportScreen
import com.muzrc.mydatahub.ui.screens.WatchlistScreen
import com.muzrc.mydatahub.ui.screens.WeatherQuakeScreen
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private object Routes {
    const val HOME = "home"
    const val CATEGORIES = "categories"
    const val WATCHLIST = "watchlist"
    const val SETTINGS = "settings"
    const val INFO = "info"
    const val CATEGORY_DETAIL = "category/{categoryId}"

    fun categoryDetail(id: String) = "category/$id"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val showBadge: Boolean = false
)

private const val RESUME_AUTO_LOCATE_COOLDOWN_MS = 5L * 60L * 1000L

@Composable
fun MYDataHubRoot(
    prefs: UserPreferences,
    preferencesRepository: UserPreferencesRepository,
    cacheManager: LocalCacheManager,
    weatherRepository: WeatherRepository,
    fuelRepository: FuelRepository,
    priceCatcherRepository: PriceCatcherRepository,
    transitRepository: TransitRepository,
    economyRepository: EconomyRepository,
    vehiclesRepository: VehiclesRepository,
    demographyRepository: DemographyRepository,
    publicSafetyRepository: PublicSafetyRepository,
    healthEducationRepository: HealthEducationRepository,
    environmentRepository: EnvironmentRepository,
    floodRepository: FloodRepository,
    scienceDigitalRepository: ScienceDigitalRepository,
    pendingNavTarget: String?,
    onNavTargetConsumed: () -> Unit
) {
    val strings = LocalAppStrings.current
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentPrefs by rememberUpdatedState(prefs)
    val currentStrings by rememberUpdatedState(strings)

    val updateState by UpdateStateHolder.state.collectAsState()
    var showLocationDialog by remember { mutableStateOf(false) }
    var floatingDismissed by remember { mutableStateOf(false) }
    var pendingFloatingDownload by remember { mutableStateOf<RemoteVersionInfo?>(null) }

    // Hybrid Location state
    var isDetectingLocation by remember { mutableStateOf(false) }
    var locationStatusMessage by remember { mutableStateOf<String?>(null) }
    var lastAutoDetectEpochMs by remember { mutableLongStateOf(0L) }
    var pendingManualDetectAfterPerm by remember { mutableStateOf(false) }

    fun runLocationDetection(silent: Boolean, enableAutoMode: Boolean) {
        if (isDetectingLocation) return
        scope.launch {
            isDetectingLocation = true
            if (!silent) {
                locationStatusMessage = currentStrings.locationDetectingMsg
            }
            val result = DeviceLocationHelper.detectCurrentDistrict(
                context = context,
                preferFastCache = silent
            )
            lastAutoDetectEpochMs = System.currentTimeMillis()
            when (result) {
                is LocationDetectResult.Success -> {
                    if (enableAutoMode) {
                        preferencesRepository.setAutoDetectedLocation(
                            result.location.state,
                            result.location.district
                        )
                    } else {
                        preferencesRepository.setLocation(
                            result.location.state,
                            result.location.district
                        )
                    }
                    locationStatusMessage = if (silent) {
                        null
                    } else {
                        currentStrings.locationDetectedFormat.format(
                            result.location.district,
                            result.location.state,
                            result.distanceKm
                        )
                    }
                }
                LocationDetectResult.PermissionDenied -> {
                    if (!silent) {
                        locationStatusMessage = currentStrings.locationPermissionDeniedMsg
                    }
                }
                LocationDetectResult.LocationDisabled -> {
                    if (!silent) {
                        locationStatusMessage = currentStrings.locationDisabledMsg
                    }
                }
                is LocationDetectResult.OutsideMalaysia -> {
                    if (!silent) {
                        locationStatusMessage = currentStrings.locationOutsideMsiaMsg
                    }
                }
                LocationDetectResult.Unavailable -> {
                    if (!silent) {
                        locationStatusMessage = currentStrings.locationUnavailableMsg
                    }
                }
            }
            isDetectingLocation = false
        }
    }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { resultMap ->
        val granted = resultMap[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            resultMap[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            DeviceLocationHelper.hasLocationPermission(context)
        val wasManual = pendingManualDetectAfterPerm
        pendingManualDetectAfterPerm = false

        if (granted) {
            runLocationDetection(silent = !wasManual, enableAutoMode = true)
        } else if (wasManual) {
            locationStatusMessage = currentStrings.locationPermissionDeniedMsg
        }
    }

    fun requestManualLocationDetection() {
        if (DeviceLocationHelper.hasLocationPermission(context)) {
            runLocationDetection(silent = false, enableAutoMode = true)
        } else {
            pendingManualDetectAfterPerm = true
            scope.launch { preferencesRepository.markLocationPermissionPrompted() }
            locationPermLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        val pending = pendingFloatingDownload
        if (pending != null) {
            pendingFloatingDownload = null
            UpdateDownloadService.startDownload(context, pending.downloadUrl, pending.latestVersion)
        }
    }

    var weatherBundle by remember { mutableStateOf<WeatherBundle?>(null) }
    var fuelBundle by remember { mutableStateOf<FuelPriceBundle?>(null) }
    var isWeatherLoading by remember { mutableStateOf(false) }
    var isFuelLoading by remember { mutableStateOf(false) }
    var weatherInitialTab by remember { mutableIntStateOf(0) }
    var pricesInitialTab by remember { mutableIntStateOf(0) }

    fun loadWeather(forceRefresh: Boolean) {
        scope.launch {
            isWeatherLoading = true
            weatherBundle = weatherRepository.loadWeatherBundle(
                state = prefs.selectedState,
                district = prefs.selectedDistrict,
                forceRefresh = forceRefresh
            )
            isWeatherLoading = false
        }
    }

    fun loadFuel(forceRefresh: Boolean) {
        scope.launch {
            isFuelLoading = true
            fuelBundle = fuelRepository.loadFuelPrices(forceRefresh = forceRefresh)
            isFuelLoading = false
        }
    }

    fun loadDashboardAll(forceRefresh: Boolean) {
        scope.launch {
            isWeatherLoading = true
            isFuelLoading = true
            val wJob = async {
                weatherRepository.loadWeatherBundle(
                    state = prefs.selectedState,
                    district = prefs.selectedDistrict,
                    forceRefresh = forceRefresh
                )
            }
            val fJob = async {
                fuelRepository.loadFuelPrices(forceRefresh = forceRefresh)
            }
            weatherBundle = wJob.await()
            fuelBundle = fJob.await()
            isWeatherLoading = false
            isFuelLoading = false
        }
    }

    fun triggerFloatingDownload(info: RemoteVersionInfo) {
        if (!ApkInstallerHelper.canRequestPackageInstalls(context)) {
            ApkInstallerHelper.openInstallPermissionSettings(context)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !AppNotificationHelper.hasNotificationPermission(context)
        ) {
            pendingFloatingDownload = info
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        UpdateDownloadService.startDownload(context, info.downloadUrl, info.latestVersion)
    }

    // Hybrid Auto-Location on App Launch (reads persisted DataStore values first)
    LaunchedEffect(Unit) {
        val persisted = preferencesRepository.readPreferencesOnce()
        if (persisted.autoDetectLocation) {
            if (DeviceLocationHelper.hasLocationPermission(context)) {
                runLocationDetection(silent = true, enableAutoMode = true)
            } else if (!persisted.locationPermissionPrompted) {
                preferencesRepository.markLocationPermissionPrompted()
                pendingManualDetectAfterPerm = false
                locationPermLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    )
                )
            }
        }
    }

    // Re-detect on foreground resume when auto mode is active & cooldown elapsed
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val now = System.currentTimeMillis()
                val elapsed = now - lastAutoDetectEpochMs
                if (currentPrefs.autoDetectLocation &&
                    DeviceLocationHelper.hasLocationPermission(context) &&
                    !isDetectingLocation &&
                    lastAutoDetectEpochMs > 0L &&
                    elapsed >= RESUME_AUTO_LOCATE_COOLDOWN_MS
                ) {
                    runLocationDetection(silent = true, enableAutoMode = true)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(prefs.autoSyncEnabled, prefs.syncIntervalMinutes) {
        DataSyncScheduler.applySchedule(
            context = context,
            enabled = prefs.autoSyncEnabled,
            intervalMinutes = prefs.syncIntervalMinutes
        )
    }

    LaunchedEffect(Unit) {
        val curr = UpdateStateHolder.state.value
        if (curr is UpdateUiState.Idle || curr is UpdateUiState.UpToDate) {
            val res = UpdateChecker.checkLatestVersion()
            val remote = res.getOrNull()
            if (remote != null && UpdateChecker.isNewerThanInstalled(remote)) {
                floatingDismissed = false
                UpdateStateHolder.update(UpdateUiState.Available(remote))
            }
        }
    }

    LaunchedEffect(prefs.selectedState, prefs.selectedDistrict) {
        isWeatherLoading = true
        weatherBundle = weatherRepository.loadWeatherBundle(
            state = prefs.selectedState,
            district = prefs.selectedDistrict,
            forceRefresh = false
        )
        isWeatherLoading = false
    }

    LaunchedEffect(Unit) {
        isFuelLoading = true
        fuelBundle = fuelRepository.loadFuelPrices(forceRefresh = false)
        isFuelLoading = false
    }

    // Rule 8: Auto-launch system installer cleanly when APK finishes downloading
    LaunchedEffect(updateState) {
        val state = updateState
        if (state is UpdateUiState.ReadyToInstall && !state.autoInstallLaunched) {
            delay(350L)
            if (ApkInstallerHelper.canRequestPackageInstalls(context)) {
                val ok = ApkInstallerHelper.launchInstaller(context, File(state.apkPath))
                if (ok) {
                    UpdateStateHolder.markAutoInstallLaunched()
                }
            }
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(pendingNavTarget) {
        val target = pendingNavTarget ?: return@LaunchedEffect
        when (target) {
            AppNotificationHelper.TARGET_WEATHER_ALERTS -> {
                weatherInitialTab = 1
                navController.navigate(Routes.categoryDetail(CategoryRegistry.ID_WEATHER_QUAKE))
            }
            AppNotificationHelper.TARGET_WEATHER_QUAKES -> {
                weatherInitialTab = 2
                navController.navigate(Routes.categoryDetail(CategoryRegistry.ID_WEATHER_QUAKE))
            }
            AppNotificationHelper.TARGET_FLOOD_PPS -> {
                navController.navigate(Routes.categoryDetail(CategoryRegistry.ID_FLOOD_PPS))
            }
            AppNotificationHelper.TARGET_FUEL -> {
                pricesInitialTab = 0
                navController.navigate(Routes.categoryDetail(CategoryRegistry.ID_PRICES_COST))
            }
            AppNotificationHelper.TARGET_PRICECATCHER -> {
                pricesInitialTab = 1
                navController.navigate(Routes.categoryDetail(CategoryRegistry.ID_PRICES_COST))
            }
            AppNotificationHelper.TARGET_APP_UPDATE -> {
                floatingDismissed = false
                val res = UpdateChecker.checkLatestVersion()
                val remote = res.getOrNull()
                if (remote != null && UpdateChecker.isNewerThanInstalled(remote)) {
                    UpdateStateHolder.update(UpdateUiState.Available(remote))
                }
                navigateTopLevel(Routes.SETTINGS)
            }
        }
        onNavTargetConsumed()
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val hasUpdateAttention = updateState is UpdateUiState.Available ||
        updateState is UpdateUiState.ReadyToInstall

    val bottomTabs = listOf(
        BottomTab(Routes.HOME, strings.navHome, Icons.Rounded.Home),
        BottomTab(Routes.CATEGORIES, strings.navCategories, Icons.Rounded.GridView),
        BottomTab(Routes.WATCHLIST, strings.navWatchlist, Icons.Rounded.Bookmark),
        BottomTab(Routes.SETTINGS, strings.navSettings, Icons.Rounded.Settings, showBadge = hasUpdateAttention),
        BottomTab(Routes.INFO, strings.navInfo, Icons.Rounded.Info)
    )

    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navigateTopLevel(tab.route) },
                            icon = {
                                if (tab.showBadge) {
                                    BadgedBox(badge = { Badge() }) {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                } else {
                                    Icon(tab.icon, contentDescription = tab.label)
                                }
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(Routes.HOME) {
                    DashboardScreen(
                        prefs = prefs,
                        updateState = updateState,
                        weatherBundle = weatherBundle,
                        fuelBundle = fuelBundle,
                        isRefreshing = isWeatherLoading || isFuelLoading,
                        isDetectingLocation = isDetectingLocation,
                        onRefresh = { loadDashboardAll(forceRefresh = true) },
                        onOpenLocationPicker = { showLocationDialog = true },
                        onDetectCurrentLocation = { requestManualLocationDetection() },
                        onOpenCategory = { id ->
                            weatherInitialTab = 0
                            pricesInitialTab = 0
                            navController.navigate(Routes.categoryDetail(id))
                        },
                        onOpenWeatherWarnings = {
                            weatherInitialTab = 1
                            navController.navigate(Routes.categoryDetail(CategoryRegistry.ID_WEATHER_QUAKE))
                        },
                        onOpenPriceCatcher = {
                            pricesInitialTab = 1
                            navController.navigate(Routes.categoryDetail(CategoryRegistry.ID_PRICES_COST))
                        },
                        onOpenSettingsUpdate = { navigateTopLevel(Routes.SETTINGS) },
                        onOpenInfo = { navigateTopLevel(Routes.INFO) }
                    )
                }

                composable(Routes.CATEGORIES) {
                    CategoriesScreen(
                        prefs = prefs,
                        onOpenCategory = { id ->
                            weatherInitialTab = 0
                            pricesInitialTab = 0
                            navController.navigate(Routes.categoryDetail(id))
                        }
                    )
                }

                composable(Routes.WATCHLIST) {
                    WatchlistScreen(
                        prefs = prefs,
                        onOpenCategory = { id ->
                            weatherInitialTab = 0
                            val hasPinnedPc = prefs.pinnedItems.any {
                                it.categoryId == CategoryRegistry.ID_PRICES_COST && it.id.startsWith("pc_")
                            }
                            pricesInitialTab = if (id == CategoryRegistry.ID_PRICES_COST && hasPinnedPc) 1 else 0
                            navController.navigate(Routes.categoryDetail(id))
                        },
                        onRemovePin = { pin ->
                            scope.launch { preferencesRepository.removePin(pin.categoryId, pin.id) }
                        }
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        prefs = prefs,
                        updateState = updateState,
                        cacheManager = cacheManager,
                        priceCatcherRepository = priceCatcherRepository,
                        vehiclesRepository = vehiclesRepository,
                        isDetectingLocation = isDetectingLocation,
                        locationStatusMessage = locationStatusMessage,
                        onLanguageChange = { lang ->
                            scope.launch { preferencesRepository.setLanguage(lang) }
                        },
                        onThemeChange = { theme ->
                            scope.launch { preferencesRepository.setThemeMode(theme) }
                        },
                        onAutoSyncChange = { enabled ->
                            scope.launch { preferencesRepository.setAutoSyncEnabled(enabled) }
                        },
                        onSyncIntervalChange = { mins ->
                            scope.launch { preferencesRepository.setSyncIntervalMinutes(mins) }
                        },
                        onNotifyWarningsChange = { enabled ->
                            scope.launch { preferencesRepository.setNotifyWeatherWarnings(enabled) }
                        },
                        onNotifyMyStateOnlyChange = { myStateOnly ->
                            scope.launch { preferencesRepository.setNotifyWarningsMyStateOnly(myStateOnly) }
                        },
                        onNotifyQuakesChange = { enabled ->
                            scope.launch { preferencesRepository.setNotifyEarthquakes(enabled) }
                        },
                        onNotifyFloodPpsChange = { enabled ->
                            scope.launch { preferencesRepository.setNotifyFloodPps(enabled) }
                        },
                        onNotifyFloodPpsMyStateOnlyChange = { myStateOnly ->
                            scope.launch { preferencesRepository.setNotifyFloodPpsMyStateOnly(myStateOnly) }
                        },
                        onNotifyDataUpdatesChange = { enabled ->
                            scope.launch { preferencesRepository.setNotifyDataUpdates(enabled) }
                        },
                        onNotifyAppUpdatesChange = { enabled ->
                            scope.launch { preferencesRepository.setNotifyAppUpdates(enabled) }
                        },
                        onAutoDetectLocationChange = { enabled ->
                            scope.launch { preferencesRepository.setAutoDetectLocation(enabled) }
                            if (enabled) {
                                requestManualLocationDetection()
                            } else {
                                locationStatusMessage = null
                            }
                        },
                        onDetectCurrentLocation = { requestManualLocationDetection() },
                        onOpenLocationPicker = { showLocationDialog = true }
                    )
                }

                composable(Routes.INFO) {
                    InfoScreen()
                }

                composable(Routes.CATEGORY_DETAIL) { entry ->
                    val catId = entry.arguments?.getString("categoryId").orEmpty()
                    when (catId) {
                        CategoryRegistry.ID_FLOOD_PPS -> {
                            FloodPpsScreen(
                                prefs = prefs,
                                floodRepository = floodRepository,
                                weatherBundle = weatherBundle,
                                onOpenWeatherWarnings = {
                                    weatherInitialTab = 1
                                    navController.navigate(Routes.categoryDetail(CategoryRegistry.ID_WEATHER_QUAKE))
                                },
                                onBack = { navController.popBackStack() },
                                onTogglePin = { item ->
                                    scope.launch { preferencesRepository.togglePin(item) }
                                }
                            )
                        }

                        CategoryRegistry.ID_WEATHER_QUAKE -> {
                            WeatherQuakeScreen(
                                prefs = prefs,
                                weatherBundle = weatherBundle,
                                isLoading = isWeatherLoading,
                                initialTab = weatherInitialTab,
                                weatherRepository = weatherRepository,
                                onRefresh = { loadWeather(forceRefresh = true) },
                                onBack = { navController.popBackStack() },
                                onTogglePin = { item ->
                                    scope.launch { preferencesRepository.togglePin(item) }
                                },
                                onMarkWarningRead = { key ->
                                    scope.launch { preferencesRepository.markWarningRead(key) }
                                },
                                onMarkAllWarningsRead = { keys ->
                                    scope.launch { preferencesRepository.markWarningsRead(keys) }
                                }
                            )
                        }

                        CategoryRegistry.ID_PRICES_COST -> {
                            FuelPriceScreen(
                                prefs = prefs,
                                fuelBundle = fuelBundle,
                                isLoading = isFuelLoading,
                                initialTab = pricesInitialTab,
                                priceCatcherRepository = priceCatcherRepository,
                                onRefresh = { loadFuel(forceRefresh = true) },
                                onBack = { navController.popBackStack() },
                                onTogglePin = { item ->
                                    scope.launch { preferencesRepository.togglePin(item) }
                                }
                            )
                        }

                        CategoryRegistry.ID_TRANSIT_GTFS -> {
                            TransitGtfsScreen(
                                prefs = prefs,
                                transitRepository = transitRepository,
                                onBack = { navController.popBackStack() },
                                onTogglePin = { item ->
                                    scope.launch { preferencesRepository.togglePin(item) }
                                }
                            )
                        }

                        CategoryRegistry.ID_ECONOMY_FINANCE -> {
                            EconomyFinanceScreen(
                                prefs = prefs,
                                economyRepository = economyRepository,
                                onBack = { navController.popBackStack() },
                                onTogglePin = { item ->
                                    scope.launch { preferencesRepository.togglePin(item) }
                                }
                            )
                        }

                        CategoryRegistry.ID_VEHICLES_JPJ -> {
                            VehiclesTransportScreen(
                                prefs = prefs,
                                vehiclesRepository = vehiclesRepository,
                                onBack = { navController.popBackStack() },
                                onTogglePin = { item ->
                                    scope.launch { preferencesRepository.togglePin(item) }
                                }
                            )
                        }

                        CategoryRegistry.ID_DEMOGRAPHY -> {
                            DemographyScreen(
                                prefs = prefs,
                                demographyRepository = demographyRepository,
                                onBack = { navController.popBackStack() },
                                onTogglePin = { item ->
                                    scope.launch { preferencesRepository.togglePin(item) }
                                }
                            )
                        }

                        CategoryRegistry.ID_PUBLIC_SAFETY -> {
                            PublicSafetyScreen(
                                prefs = prefs,
                                publicSafetyRepository = publicSafetyRepository,
                                onBack = { navController.popBackStack() },
                                onTogglePin = { item ->
                                    scope.launch { preferencesRepository.togglePin(item) }
                                }
                            )
                        }

                        CategoryRegistry.ID_HEALTH_EDUCATION -> {
                            HealthEducationScreen(
                                prefs = prefs,
                                healthEducationRepository = healthEducationRepository,
                                onBack = { navController.popBackStack() },
                                onTogglePin = { item ->
                                    scope.launch { preferencesRepository.togglePin(item) }
                                }
                            )
                        }

                        CategoryRegistry.ID_ENVIRONMENT_UTILITIES -> {
                            EnvironmentUtilitiesScreen(
                                prefs = prefs,
                                environmentRepository = environmentRepository,
                                onBack = { navController.popBackStack() },
                                onTogglePin = { item ->
                                    scope.launch { preferencesRepository.togglePin(item) }
                                }
                            )
                        }

                        CategoryRegistry.ID_SCIENCE_DIGITAL -> {
                            ScienceDigitalScreen(
                                prefs = prefs,
                                scienceDigitalRepository = scienceDigitalRepository,
                                onBack = { navController.popBackStack() },
                                onTogglePin = { item ->
                                    scope.launch { preferencesRepository.togglePin(item) }
                                }
                            )
                        }

                        else -> {
                            val mod = CategoryRegistry.findById(catId) ?: CategoryRegistry.allModules.first()
                            CategoryPlaceholderScreen(
                                module = mod,
                                prefs = prefs,
                                onBack = { navController.popBackStack() },
                                onTogglePin = { item ->
                                    scope.launch { preferencesRepository.togglePin(item) }
                                }
                            )
                        }
                    }
                }
            }

            if (currentRoute != Routes.SETTINGS) {
                FloatingUpdateBanner(
                    updateState = updateState,
                    dismissed = floatingDismissed,
                    onDownloadNow = { info -> triggerFloatingDownload(info) },
                    onInstallNow = { path ->
                        if (!ApkInstallerHelper.canRequestPackageInstalls(context)) {
                            ApkInstallerHelper.openInstallPermissionSettings(context)
                        } else {
                            ApkInstallerHelper.launchInstaller(context, File(path))
                        }
                    },
                    onCancelDownload = { UpdateDownloadService.cancelDownload(context) },
                    onDismissLater = { floatingDismissed = true },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }

    if (showLocationDialog) {
        LocationPickerDialog(
            currentState = prefs.selectedState,
            currentDistrict = prefs.selectedDistrict,
            autoDetectEnabled = prefs.autoDetectLocation,
            isDetectingLocation = isDetectingLocation,
            locationStatusMessage = locationStatusMessage,
            onDetectCurrentLocation = { requestManualLocationDetection() },
            onDismiss = { showLocationDialog = false },
            onSelect = { state, district ->
                locationStatusMessage = null
                scope.launch { preferencesRepository.setManualLocation(state, district) }
            }
        )
    }
}
