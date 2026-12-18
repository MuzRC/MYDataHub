package com.muzrc.mydatahub.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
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
    val pinnedItems: List<PinnedItem> = emptyList()
)

class UserPreferencesRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("app_theme_mode")
        val SELECTED_STATE = stringPreferencesKey("selected_state")
        val SELECTED_DISTRICT = stringPreferencesKey("selected_district")
        val PINNED_ITEMS_JSON = stringPreferencesKey("pinned_items_json")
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
            pinnedItems = pins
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
