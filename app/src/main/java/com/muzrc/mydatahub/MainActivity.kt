package com.muzrc.mydatahub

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
import com.muzrc.mydatahub.core.preferences.AppThemeMode
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.ui.MYDataHubRoot
import com.muzrc.mydatahub.ui.theme.MYDataHubTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as MYDataHubApp

        setContent {
            val prefs by app.preferencesRepository.preferencesFlow.collectAsState(
                initial = UserPreferences()
            )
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
                        fuelRepository = app.fuelRepository
                    )
                }
            }
        }
    }
}
