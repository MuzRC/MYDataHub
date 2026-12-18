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
import com.muzrc.mydatahub.ui.components.LocationPickerDialog
import com.muzrc.mydatahub.ui.screens.CategoriesScreen
import com.muzrc.mydatahub.ui.screens.CategoryPlaceholderScreen
import com.muzrc.mydatahub.ui.screens.DashboardScreen
import com.muzrc.mydatahub.ui.screens.SettingsScreen
import com.muzrc.mydatahub.ui.screens.WatchlistScreen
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
    cacheManager: LocalCacheManager
) {
    val strings = LocalAppStrings.current
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val updateState by UpdateStateHolder.state.collectAsState()
    var showLocationDialog by remember { mutableStateOf(false) }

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
                    onOpenLocationPicker = { showLocationDialog = true },
                    onOpenCategory = { id -> navController.navigate(Routes.categoryDetail(id)) },
                    onOpenSettingsUpdate = { navigateTopLevel(Routes.SETTINGS) }
                )
            }

            composable(Routes.CATEGORIES) {
                CategoriesScreen(
                    prefs = prefs,
                    onOpenCategory = { id -> navController.navigate(Routes.categoryDetail(id)) }
                )
            }

            composable(Routes.WATCHLIST) {
                WatchlistScreen(
                    prefs = prefs,
                    onOpenCategory = { id -> navController.navigate(Routes.categoryDetail(id)) },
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
