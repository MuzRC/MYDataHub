package com.muzrc.mydatahub

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.muzrc.mydatahub.core.i18n.LocalAppStrings
import com.muzrc.mydatahub.core.i18n.stringsFor
import com.muzrc.mydatahub.core.notifications.AppNotificationHelper
import com.muzrc.mydatahub.core.preferences.AppThemeMode
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.ui.MYDataHubRoot
import com.muzrc.mydatahub.ui.theme.MYDataHubTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val pendingNavTargetFlow = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleNavIntent(intent)

        val app = application as MYDataHubApp

        setContent {
            val prefs by app.preferencesRepository.preferencesFlow.collectAsState(
                initial = UserPreferences()
            )
            val pendingTarget by pendingNavTargetFlow.collectAsState()
            val isDark = when (prefs.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            val strings = stringsFor(prefs.language)

            CompositionLocalProvider(LocalAppStrings provides strings) {
                MYDataHubTheme(darkTheme = isDark) {
                    MYDataHubRoot(
                        prefs = prefs,
                        preferencesRepository = app.preferencesRepository,
                        cacheManager = app.cacheManager,
                        weatherRepository = app.weatherRepository,
                        fuelRepository = app.fuelRepository,
                        priceCatcherRepository = app.priceCatcherRepository,
                        transitRepository = app.transitRepository,
                        economyRepository = app.economyRepository,
                        vehiclesRepository = app.vehiclesRepository,
                        demographyRepository = app.demographyRepository,
                        publicSafetyRepository = app.publicSafetyRepository,
                        healthEducationRepository = app.healthEducationRepository,
                        environmentRepository = app.environmentRepository,
                        floodRepository = app.floodRepository,
                        scienceDigitalRepository = app.scienceDigitalRepository,
                        pendingNavTarget = pendingTarget,
                        onNavTargetConsumed = { pendingNavTargetFlow.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNavIntent(intent)
    }

    private fun handleNavIntent(intent: Intent?) {
        val target = intent?.getStringExtra(AppNotificationHelper.EXTRA_NAV_TARGET)
        if (!target.isNullOrBlank()) {
            pendingNavTargetFlow.value = target
            intent.removeExtra(AppNotificationHelper.EXTRA_NAV_TARGET)
        }
    }
}
