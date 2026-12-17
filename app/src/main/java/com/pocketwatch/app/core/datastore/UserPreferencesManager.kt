package com.pocketwatch.app.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pocketwatch.app.domain.model.LibraryLayout
import com.pocketwatch.app.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pocketwatch_preferences")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val libraryLayout: LibraryLayout = LibraryLayout.GRID,
    val artworkCachingEnabled: Boolean = true,
    val wifiOnlyMetadataRefresh: Boolean = true,
    val tmdbApiKeyOverride: String = "",
    val igdbProxyBaseUrlOverride: String = ""
)

@Singleton
class UserPreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LIBRARY_LAYOUT = stringPreferencesKey("library_layout")
        val ARTWORK_CACHING = booleanPreferencesKey("artwork_caching")
        val WIFI_ONLY_REFRESH = booleanPreferencesKey("wifi_only_refresh")
        val TMDB_API_KEY_OVERRIDE = stringPreferencesKey("tmdb_api_key_override")
        val IGDB_PROXY_URL_OVERRIDE = stringPreferencesKey("igdb_proxy_url_override")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.DARK,
            libraryLayout = prefs[Keys.LIBRARY_LAYOUT]?.let {
                runCatching { LibraryLayout.valueOf(it) }.getOrNull()
            } ?: LibraryLayout.GRID,
            artworkCachingEnabled = prefs[Keys.ARTWORK_CACHING] ?: true,
            wifiOnlyMetadataRefresh = prefs[Keys.WIFI_ONLY_REFRESH] ?: true,
            tmdbApiKeyOverride = prefs[Keys.TMDB_API_KEY_OVERRIDE] ?: "",
            igdbProxyBaseUrlOverride = prefs[Keys.IGDB_PROXY_URL_OVERRIDE] ?: ""
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLibraryLayout(layout: LibraryLayout) {
        context.dataStore.edit { it[Keys.LIBRARY_LAYOUT] = layout.name }
    }

    suspend fun setArtworkCachingEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ARTWORK_CACHING] = enabled }
    }

    suspend fun setWifiOnlyMetadataRefresh(wifiOnly: Boolean) {
        context.dataStore.edit { it[Keys.WIFI_ONLY_REFRESH] = wifiOnly }
    }

    suspend fun setTmdbApiKeyOverride(key: String) {
        context.dataStore.edit { it[Keys.TMDB_API_KEY_OVERRIDE] = key.trim() }
    }

    suspend fun setIgdbProxyUrlOverride(url: String) {
        context.dataStore.edit { it[Keys.IGDB_PROXY_URL_OVERRIDE] = url.trim() }
    }
}
