package com.muzrc.mydatahub

import android.app.Application
import com.muzrc.mydatahub.core.cache.LocalCacheManager
import com.muzrc.mydatahub.core.nativebridge.RustCore
import com.muzrc.mydatahub.core.preferences.UserPreferencesRepository

class MYDataHubApp : Application() {

    lateinit var preferencesRepository: UserPreferencesRepository
        private set

    lateinit var cacheManager: LocalCacheManager
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = UserPreferencesRepository(applicationContext)
        cacheManager = LocalCacheManager(applicationContext)
        RustCore.healthCheck()
    }
}
