package com.muzrc.mydatahub

import android.app.Application
import com.muzrc.mydatahub.core.cache.LocalCacheManager
import com.muzrc.mydatahub.core.nativebridge.RustCore
import com.muzrc.mydatahub.core.network.DataGovApiClient
import com.muzrc.mydatahub.core.notifications.AppNotificationHelper
import com.muzrc.mydatahub.core.preferences.UserPreferencesRepository
import com.muzrc.mydatahub.core.sync.DataSyncScheduler
import com.muzrc.mydatahub.data.fuel.FuelRepository
import com.muzrc.mydatahub.data.pricecatcher.PriceCatcherRepository
import com.muzrc.mydatahub.data.weather.WeatherRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MYDataHubApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var preferencesRepository: UserPreferencesRepository
        private set

    lateinit var cacheManager: LocalCacheManager
        private set

    lateinit var dataGovApiClient: DataGovApiClient
        private set

    lateinit var weatherRepository: WeatherRepository
        private set

    lateinit var fuelRepository: FuelRepository
        private set

    lateinit var priceCatcherRepository: PriceCatcherRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = UserPreferencesRepository(applicationContext)
        cacheManager = LocalCacheManager(applicationContext)
        dataGovApiClient = DataGovApiClient(cacheManager)
        weatherRepository = WeatherRepository(dataGovApiClient)
        fuelRepository = FuelRepository(dataGovApiClient)
        priceCatcherRepository = PriceCatcherRepository(applicationContext)

        RustCore.healthCheck()
        AppNotificationHelper.ensureChannels(applicationContext)

        appScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            DataSyncScheduler.applySchedule(
                context = applicationContext,
                enabled = prefs.autoSyncEnabled,
                intervalMinutes = prefs.syncIntervalMinutes
            )
        }
    }
}
