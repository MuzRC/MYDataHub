package com.muzrc.mydatahub

import android.app.Application
import com.muzrc.mydatahub.core.cache.LocalCacheManager
import com.muzrc.mydatahub.core.nativebridge.RustCore
import com.muzrc.mydatahub.core.network.DataGovApiClient
import com.muzrc.mydatahub.core.preferences.UserPreferencesRepository
import com.muzrc.mydatahub.data.fuel.FuelRepository
import com.muzrc.mydatahub.data.weather.WeatherRepository

class MYDataHubApp : Application() {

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

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = UserPreferencesRepository(applicationContext)
        cacheManager = LocalCacheManager(applicationContext)
        dataGovApiClient = DataGovApiClient(cacheManager)
        weatherRepository = WeatherRepository(dataGovApiClient)
        fuelRepository = FuelRepository(dataGovApiClient)
        RustCore.healthCheck()
    }
}
