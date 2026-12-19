package com.muzrc.mydatahub.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mydatahub_prefs")

enum class AppLanguage(val code: String) {
    BM("ms"),
    EN("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: BM
    }
}

enum class AppThemeMode(val code: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromCode(code: String?): AppThemeMode =
            entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

@Serializable
data class PinnedItem(
    val id: String,
    val categoryId: String,
    val title: String,
    val subtitle: String,
    val metadataJson: String = "{}"
)

data class UserPreferences(
    val language: AppLanguage = AppLanguage.BM,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val selectedState: String = "Sabah",
    val selectedDistrict: String = "Kota Kinabalu",
    val autoDetectLocation: Boolean = true,
    val locationPermissionPrompted: Boolean = false,
    val pinnedItems: List<PinnedItem> = emptyList(),
    val readWarningIds: Set<String> = emptySet(),
    // Auto-sync & Notifications
    val autoSyncEnabled: Boolean = true,
    val syncIntervalMinutes: Int = 30,
    val notifyWeatherWarnings: Boolean = true,
    val notifyWarningsMyStateOnly: Boolean = true,
    val notifyEarthquakes: Boolean = true,
    val notifyFloodPps: Boolean = true,
    val notifyFloodPpsMyStateOnly: Boolean = true,
    val notifyDataUpdates: Boolean = true,
    val notifyAppUpdates: Boolean = true
)

data class NotificationTrackingState(
    val lastWarningSig: String = "",
    val lastQuakeSig: String = "",
    val lastFloodPpsSig: String = "",
    val lastFuelDate: String = "",
    val lastPriceCatcherDate: String = "",
    val lastAppVersionCode: Int = 0,
    val lastAppVersionName: String = "",
    val lastFuelSyncEpochMs: Long = 0L,
    val lastPriceCatcherSyncEpochMs: Long = 0L,
    val lastAppCheckEpochMs: Long = 0L,
    val lastFloodSyncEpochMs: Long = 0L
)

class UserPreferencesRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("app_theme_mode")
        val SELECTED_STATE = stringPreferencesKey("selected_state")
        val SELECTED_DISTRICT = stringPreferencesKey("selected_district")
        val AUTO_DETECT_LOCATION = booleanPreferencesKey("auto_detect_location")
        val LOCATION_PERMISSION_PROMPTED = booleanPreferencesKey("location_permission_prompted")
        val PINNED_ITEMS_JSON = stringPreferencesKey("pinned_items_json")
        val READ_WARNING_IDS = stringSetPreferencesKey("read_warning_ids")

        val AUTO_SYNC_ENABLED = booleanPreferencesKey("auto_sync_enabled")
        val SYNC_INTERVAL_MIN = intPreferencesKey("sync_interval_minutes")
        val NOTIFY_WEATHER_WARNINGS = booleanPreferencesKey("notify_weather_warnings")
        val NOTIFY_WARNINGS_MY_STATE_ONLY = booleanPreferencesKey("notify_warnings_my_state_only")
        val NOTIFY_EARTHQUAKES = booleanPreferencesKey("notify_earthquakes")
        val NOTIFY_FLOOD_PPS = booleanPreferencesKey("notify_flood_pps")
        val NOTIFY_FLOOD_PPS_MY_STATE_ONLY = booleanPreferencesKey("notify_flood_pps_my_state_only")
        val NOTIFY_DATA_UPDATES = booleanPreferencesKey("notify_data_updates")
        val NOTIFY_APP_UPDATES = booleanPreferencesKey("notify_app_updates")

        val LAST_WARNING_SIG = stringPreferencesKey("last_notified_warning_sig")
        val LAST_QUAKE_SIG = stringPreferencesKey("last_notified_quake_sig")
        val LAST_FLOOD_PPS_SIG = stringPreferencesKey("last_notified_flood_pps_sig")
        val LAST_FUEL_DATE = stringPreferencesKey("last_notified_fuel_date")
        val LAST_PC_DATE = stringPreferencesKey("last_notified_pc_date")
        val LAST_APP_VER_CODE = intPreferencesKey("last_notified_app_version_code")
        val LAST_APP_VER_NAME = stringPreferencesKey("last_notified_app_version_name")
        val LAST_FUEL_SYNC_MS = longPreferencesKey("last_fuel_sync_epoch_ms")
        val LAST_PC_SYNC_MS = longPreferencesKey("last_pc_sync_epoch_ms")
        val LAST_APP_CHECK_MS = longPreferencesKey("last_app_check_epoch_ms")
        val LAST_FLOOD_SYNC_MS = longPreferencesKey("last_flood_sync_epoch_ms")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val rawPins = prefs[Keys.PINNED_ITEMS_JSON]
        val pins = if (rawPins.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching { json.decodeFromString<List<PinnedItem>>(rawPins) }.getOrDefault(emptyList())
        }

        UserPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            themeMode = AppThemeMode.fromCode(prefs[Keys.THEME_MODE]),
            selectedState = prefs[Keys.SELECTED_STATE] ?: "Sabah",
            selectedDistrict = prefs[Keys.SELECTED_DISTRICT] ?: "Kota Kinabalu",
            autoDetectLocation = prefs[Keys.AUTO_DETECT_LOCATION] ?: true,
            locationPermissionPrompted = prefs[Keys.LOCATION_PERMISSION_PROMPTED] ?: false,
            pinnedItems = pins,
            readWarningIds = prefs[Keys.READ_WARNING_IDS] ?: emptySet(),
            autoSyncEnabled = prefs[Keys.AUTO_SYNC_ENABLED] ?: true,
            syncIntervalMinutes = (prefs[Keys.SYNC_INTERVAL_MIN] ?: 30).coerceIn(15, 120),
            notifyWeatherWarnings = prefs[Keys.NOTIFY_WEATHER_WARNINGS] ?: true,
            notifyWarningsMyStateOnly = prefs[Keys.NOTIFY_WARNINGS_MY_STATE_ONLY] ?: true,
            notifyEarthquakes = prefs[Keys.NOTIFY_EARTHQUAKES] ?: true,
            notifyFloodPps = prefs[Keys.NOTIFY_FLOOD_PPS] ?: true,
            notifyFloodPpsMyStateOnly = prefs[Keys.NOTIFY_FLOOD_PPS_MY_STATE_ONLY] ?: true,
            notifyDataUpdates = prefs[Keys.NOTIFY_DATA_UPDATES] ?: true,
            notifyAppUpdates = prefs[Keys.NOTIFY_APP_UPDATES] ?: true
        )
    }

    suspend fun readPreferencesOnce(): UserPreferences = preferencesFlow.first()

    suspend fun readTrackingState(): NotificationTrackingState {
        val prefs = context.dataStore.data.first()
        return NotificationTrackingState(
            lastWarningSig = prefs[Keys.LAST_WARNING_SIG].orEmpty(),
            lastQuakeSig = prefs[Keys.LAST_QUAKE_SIG].orEmpty(),
            lastFloodPpsSig = prefs[Keys.LAST_FLOOD_PPS_SIG].orEmpty(),
            lastFuelDate = prefs[Keys.LAST_FUEL_DATE].orEmpty(),
            lastPriceCatcherDate = prefs[Keys.LAST_PC_DATE].orEmpty(),
            lastAppVersionCode = prefs[Keys.LAST_APP_VER_CODE] ?: 0,
            lastAppVersionName = prefs[Keys.LAST_APP_VER_NAME].orEmpty(),
            lastFuelSyncEpochMs = prefs[Keys.LAST_FUEL_SYNC_MS] ?: 0L,
            lastPriceCatcherSyncEpochMs = prefs[Keys.LAST_PC_SYNC_MS] ?: 0L,
            lastAppCheckEpochMs = prefs[Keys.LAST_APP_CHECK_MS] ?: 0L,
            lastFloodSyncEpochMs = prefs[Keys.LAST_FLOOD_SYNC_MS] ?: 0L
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.code }
    }

    suspend fun setLocation(state: String, district: String) {
        context.dataStore.edit {
            it[Keys.SELECTED_STATE] = state
            it[Keys.SELECTED_DISTRICT] = district
        }
    }

    suspend fun setManualLocation(state: String, district: String) {
        context.dataStore.edit {
            it[Keys.SELECTED_STATE] = state
            it[Keys.SELECTED_DISTRICT] = district
            it[Keys.AUTO_DETECT_LOCATION] = false
        }
    }

    suspend fun setAutoDetectedLocation(state: String, district: String) {
        context.dataStore.edit {
            it[Keys.SELECTED_STATE] = state
            it[Keys.SELECTED_DISTRICT] = district
            it[Keys.AUTO_DETECT_LOCATION] = true
        }
    }

    suspend fun setAutoDetectLocation(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_DETECT_LOCATION] = enabled }
    }

    suspend fun markLocationPermissionPrompted() {
        context.dataStore.edit { it[Keys.LOCATION_PERMISSION_PROMPTED] = true }
    }

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SYNC_ENABLED] = enabled }
    }

    suspend fun setSyncIntervalMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.SYNC_INTERVAL_MIN] = minutes.coerceIn(15, 120) }
    }

    suspend fun setNotifyWeatherWarnings(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_WEATHER_WARNINGS] = enabled }
    }

    suspend fun setNotifyWarningsMyStateOnly(myStateOnly: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_WARNINGS_MY_STATE_ONLY] = myStateOnly }
    }

    suspend fun setNotifyEarthquakes(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_EARTHQUAKES] = enabled }
    }

    suspend fun setNotifyFloodPps(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_FLOOD_PPS] = enabled }
    }

    suspend fun setNotifyFloodPpsMyStateOnly(myStateOnly: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_FLOOD_PPS_MY_STATE_ONLY] = myStateOnly }
    }

    suspend fun setNotifyDataUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_DATA_UPDATES] = enabled }
    }

    suspend fun setNotifyAppUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_APP_UPDATES] = enabled }
    }

    suspend fun saveLastWarningSig(sig: String) {
        context.dataStore.edit { it[Keys.LAST_WARNING_SIG] = sig }
    }

    suspend fun saveLastQuakeSig(sig: String) {
        context.dataStore.edit { it[Keys.LAST_QUAKE_SIG] = sig }
    }

    suspend fun saveFloodSyncResult(sig: String, syncEpochMs: Long) {
        context.dataStore.edit {
            it[Keys.LAST_FLOOD_PPS_SIG] = sig
            it[Keys.LAST_FLOOD_SYNC_MS] = syncEpochMs
        }
    }

    suspend fun saveFloodCheckTimestamp(syncEpochMs: Long) {
        context.dataStore.edit { it[Keys.LAST_FLOOD_SYNC_MS] = syncEpochMs }
    }

    suspend fun saveFuelSyncResult(latestDate: String, syncEpochMs: Long) {
        context.dataStore.edit {
            if (latestDate.isNotBlank()) it[Keys.LAST_FUEL_DATE] = latestDate
            it[Keys.LAST_FUEL_SYNC_MS] = syncEpochMs
        }
    }

    suspend fun savePriceCatcherSyncResult(latestDate: String, syncEpochMs: Long) {
        context.dataStore.edit {
            if (latestDate.isNotBlank()) it[Keys.LAST_PC_DATE] = latestDate
            it[Keys.LAST_PC_SYNC_MS] = syncEpochMs
        }
    }

    suspend fun saveAppUpdateNotified(versionCode: Int, versionName: String, checkEpochMs: Long) {
        context.dataStore.edit {
            it[Keys.LAST_APP_VER_CODE] = versionCode
            it[Keys.LAST_APP_VER_NAME] = versionName
            it[Keys.LAST_APP_CHECK_MS] = checkEpochMs
        }
    }

    suspend fun saveAppCheckTimestamp(checkEpochMs: Long) {
        context.dataStore.edit { it[Keys.LAST_APP_CHECK_MS] = checkEpochMs }
    }

    suspend fun markWarningRead(warningKey: String) {
        if (warningKey.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.READ_WARNING_IDS] ?: emptySet()
            val updated = (current + warningKey).toList().takeLast(80).toSet()
            prefs[Keys.READ_WARNING_IDS] = updated
        }
    }

    suspend fun markWarningsRead(warningKeys: Collection<String>) {
        val valid = warningKeys.filter { it.isNotBlank() }
        if (valid.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.READ_WARNING_IDS] ?: emptySet()
            val updated = (current + valid).toList().takeLast(80).toSet()
            prefs[Keys.READ_WARNING_IDS] = updated
        }
    }

    suspend fun togglePin(item: PinnedItem) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_ITEMS_JSON]?.let { raw ->
                runCatching { json.decodeFromString<List<PinnedItem>>(raw) }.getOrDefault(emptyList())
            } ?: emptyList()

            val updated = if (current.any { it.id == item.id && it.categoryId == item.categoryId }) {
                current.filterNot { it.id == item.id && it.categoryId == item.categoryId }
            } else {
                listOf(item) + current
            }
            prefs[Keys.PINNED_ITEMS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun removePin(categoryId: String, itemId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_ITEMS_JSON]?.let { raw ->
                runCatching { json.decodeFromString<List<PinnedItem>>(raw) }.getOrDefault(emptyList())
            } ?: emptyList()
            val updated = current.filterNot { it.id == itemId && it.categoryId == categoryId }
            prefs[Keys.PINNED_ITEMS_JSON] = json.encodeToString(updated)
        }
    }
}
