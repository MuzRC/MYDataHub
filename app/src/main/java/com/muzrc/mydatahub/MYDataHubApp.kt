package com.muzrc.mydatahub

import android.app.Application
import com.muzrc.mydatahub.core.cache.LocalCacheManager
import com.muzrc.mydatahub.core.nativebridge.RustCore
import com.muzrc.mydatahub.core.network.DataGovApiClient
import com.muzrc.mydatahub.core.notifications.AppNotificationHelper
import com.muzrc.mydatahub.core.preferences.UserPreferencesRepository
import com.muzrc.mydatahub.core.sync.DataSyncScheduler
import com.muzrc.mydatahub.data.demography.DemographyRepository
import com.muzrc.mydatahub.data.digital.ScienceDigitalRepository
import com.muzrc.mydatahub.data.economy.EconomyRepository
import com.muzrc.mydatahub.data.environment.EnvironmentRepository
import com.muzrc.mydatahub.data.flood.FloodRepository
import com.muzrc.mydatahub.data.fuel.FuelRepository
import com.muzrc.mydatahub.data.pricecatcher.PriceCatcherRepository
import com.muzrc.mydatahub.data.safety.PublicSafetyRepository
import com.muzrc.mydatahub.data.social.HealthEducationRepository
import com.muzrc.mydatahub.data.transit.TransitRepository
import com.muzrc.mydatahub.data.vehicles.VehiclesRepository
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

    lateinit var transitRepository: TransitRepository
        private set

    lateinit var economyRepository: EconomyRepository
        private set

    lateinit var vehiclesRepository: VehiclesRepository
        private set

    lateinit var demographyRepository: DemographyRepository
        private set

    lateinit var publicSafetyRepository: PublicSafetyRepository
        private set

    lateinit var healthEducationRepository: HealthEducationRepository
        private set

    lateinit var environmentRepository: EnvironmentRepository
        private set

    lateinit var floodRepository: FloodRepository
        private set

    lateinit var scienceDigitalRepository: ScienceDigitalRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = UserPreferencesRepository(applicationContext)
        cacheManager = LocalCacheManager(applicationContext)
        dataGovApiClient = DataGovApiClient(cacheManager)
        weatherRepository = WeatherRepository(dataGovApiClient)
        fuelRepository = FuelRepository(dataGovApiClient)
        priceCatcherRepository = PriceCatcherRepository(applicationContext)
        transitRepository = TransitRepository(cacheManager)
        economyRepository = EconomyRepository(dataGovApiClient, cacheManager)
        vehiclesRepository = VehiclesRepository(applicationContext, dataGovApiClient)
        demographyRepository = DemographyRepository(dataGovApiClient)
        publicSafetyRepository = PublicSafetyRepository(dataGovApiClient)
        healthEducationRepository = HealthEducationRepository(dataGovApiClient)
        environmentRepository = EnvironmentRepository(dataGovApiClient)
        floodRepository = FloodRepository(dataGovApiClient)
        scienceDigitalRepository = ScienceDigitalRepository(dataGovApiClient)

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
