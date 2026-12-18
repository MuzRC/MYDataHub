package com.muzrc.mydatahub.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.muzrc.mydatahub.core.cache.LocalCacheManager
import com.muzrc.mydatahub.core.i18n.LocalAppStrings
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.core.preferences.UserPreferencesRepository
import com.muzrc.mydatahub.core.registry.CategoryRegistry
import com.muzrc.mydatahub.core.updater.ApkInstallerHelper
import com.muzrc.mydatahub.core.updater.UpdateStateHolder
import com.muzrc.mydatahub.core.updater.UpdateUiState
import com.muzrc.mydatahub.data.fuel.FuelPriceBundle
import com.muzrc.mydatahub.data.fuel.FuelRepository
import com.muzrc.mydatahub.data.weather.WeatherBundle
import com.muzrc.mydatahub.data.weather.WeatherRepository
import com.muzrc.mydatahub.ui.components.LocationPickerDialog
import com.muzrc.mydatahub.ui.screens.CategoriesScreen
import com.muzrc.mydatahub.ui.screens.CategoryPlaceholderScreen
import com.muzrc.mydatahub.ui.screens.DashboardScreen
import com.muzrc.mydatahub.ui.screens.FuelPriceScreen
import com.muzrc.mydatahub.ui.screens.SettingsScreen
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
    const val CATEGORY_DETAIL = "category/{categoryId}"

    fun categoryDetail(id: String) = "category/$id"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val showBadge: Boolean = false
)

@Composable
fun MYDataHubRoot(
    prefs: UserPreferences,
    preferencesRepository: UserPreferencesRepository,
    cacheManager: LocalCacheManager,
    weatherRepository: WeatherRepository,
    fuelRepository: FuelRepository
) {
    val strings = LocalAppStrings.current
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val updateState by UpdateStateHolder.state.collectAsState()
    var showLocationDialog by remember { mutableStateOf(false) }

    // Shared Phase 1 live state (auto-refreshed when location changes, backed by Rust zlib cache)
    var weatherBundle by remember { mutableStateOf<WeatherBundle?>(null) }
    var fuelBundle by remember { mutableStateOf<FuelPriceBundle?>(null) }
    var isWeatherLoading by remember { mutableStateOf(false) }
    var isFuelLoading by remember { mutableStateOf(false) }
    var weatherInitialTab by remember { mutableIntStateOf(0) }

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

    // Automatically reload weather when user switches global state/district
    LaunchedEffect(prefs.selectedState, prefs.selectedDistrict) {
        isWeatherLoading = true
        weatherBundle = weatherRepository.loadWeatherBundle(
            state = prefs.selectedState,
            district = prefs.selectedDistrict,
            forceRefresh = false
        )
        isWeatherLoading = false
    }

    // Load weekly fuel prices once on app start (served from cache if still fresh)
    LaunchedEffect(Unit) {
        isFuelLoading = true
        fuelBundle = fuelRepository.loadFuelPrices(forceRefresh = false)
        isFuelLoading = false
    }

    // Rule 8: If APK download finished while screen was off, auto-launch system installer cleanly on resume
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

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val hasUpdateAttention = updateState is UpdateUiState.Available ||
        updateState is UpdateUiState.ReadyToInstall

    val bottomTabs = listOf(
        BottomTab(Routes.HOME, strings.navHome, Icons.Rounded.Home),
        BottomTab(Routes.CATEGORIES, strings.navCategories, Icons.Rounded.GridView),
        BottomTab(Routes.WATCHLIST, strings.navWatchlist, Icons.Rounded.Bookmark),
        BottomTab(Routes.SETTINGS, strings.navSettings, Icons.Rounded.Settings, showBadge = hasUpdateAttention)
    )

    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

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
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                DashboardScreen(
                    prefs = prefs,
                    updateState = updateState,
                    weatherBundle = weatherBundle,
                    fuelBundle = fuelBundle,
                    isRefreshing = isWeatherLoading || isFuelLoading,
                    onRefresh = { loadDashboardAll(forceRefresh = true) },
                    onOpenLocationPicker = { showLocationDialog = true },
                    onOpenCategory = { id ->
                        weatherInitialTab = 0
                        navController.navigate(Routes.categoryDetail(id))
                    },
                    onOpenWeatherWarnings = {
                        weatherInitialTab = 1
                        navController.navigate(Routes.categoryDetail(CategoryRegistry.ID_WEATHER_QUAKE))
                    },
                    onOpenSettingsUpdate = { navigateTopLevel(Routes.SETTINGS) }
                )
            }

            composable(Routes.CATEGORIES) {
                CategoriesScreen(
                    prefs = prefs,
                    onOpenCategory = { id ->
                        weatherInitialTab = 0
                        navController.navigate(Routes.categoryDetail(id))
                    }
                )
            }

            composable(Routes.WATCHLIST) {
                WatchlistScreen(
                    prefs = prefs,
                    onOpenCategory = { id ->
                        weatherInitialTab = 0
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
                    onLanguageChange = { lang ->
                        scope.launch { preferencesRepository.setLanguage(lang) }
                    },
                    onThemeChange = { theme ->
                        scope.launch { preferencesRepository.setThemeMode(theme) }
                    },
                    onOpenLocationPicker = { showLocationDialog = true }
                )
            }

            composable(Routes.CATEGORY_DETAIL) { entry ->
                val catId = entry.arguments?.getString("categoryId").orEmpty()
                when (catId) {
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
                            }
                        )
                    }

                    CategoryRegistry.ID_PRICES_COST -> {
                        FuelPriceScreen(
                            prefs = prefs,
                            fuelBundle = fuelBundle,
                            isLoading = isFuelLoading,
                            onRefresh = { loadFuel(forceRefresh = true) },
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
    }

    if (showLocationDialog) {
        LocationPickerDialog(
            currentState = prefs.selectedState,
            currentDistrict = prefs.selectedDistrict,
            onDismiss = { showLocationDialog = false },
            onSelect = { state, district ->
                scope.launch { preferencesRepository.setLocation(state, district) }
            }
        )
    }
}
