package com.pocketwatch.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pocketwatch.app.core.backup.BackupManager
import com.pocketwatch.app.core.datastore.UserPreferences
import com.pocketwatch.app.core.datastore.UserPreferencesManager
import com.pocketwatch.app.data.repository.ArtworkCacheManager
import com.pocketwatch.app.data.repository.CollectionRepository
import com.pocketwatch.app.data.repository.MediaRepository
import com.pocketwatch.app.domain.model.LibraryLayout
import com.pocketwatch.app.domain.model.MediaCollection
import com.pocketwatch.app.domain.model.MediaItem
import com.pocketwatch.app.domain.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class ProfileUiState(
    val totalEntries: Int = 0,
    val favorites: List<MediaItem> = emptyList(),
    val collections: List<MediaCollection> = emptyList(),
    val yearlyActivityCount: Int = 0,
    val preferences: UserPreferences = UserPreferences(),
    val cacheSizeBytes: Long = 0L,
    val statusMessage: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    mediaRepository: MediaRepository,
    private val collectionRepository: CollectionRepository,
    private val preferencesManager: UserPreferencesManager,
    private val artworkCacheManager: ArtworkCacheManager,
    private val backupManager: BackupManager
) : ViewModel() {

    private val cacheSizeFlow = MutableStateFlow(0L)
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    init {
        refreshCacheSize()
    }

    val uiState: StateFlow<ProfileUiState> = combine(
        mediaRepository.observeAllMedia(),
        mediaRepository.observeFavorites(),
        collectionRepository.observeAllCollections(),
        mediaRepository.observeAllActivity(),
        combine(preferencesManager.preferences, cacheSizeFlow, statusMessageFlow) { prefs, cache, msg ->
            Triple(prefs, cache, msg)
        }
    ) { allMedia, favorites, collections, activity, triple ->
        val currentYear = LocalDate.now().year
        val zone = ZoneId.systemDefault()
        val yearCount = activity.count {
            Instant.ofEpochMilli(it.log.consumedAt).atZone(zone).year == currentYear
        }
        ProfileUiState(
            totalEntries = allMedia.size,
            favorites = favorites,
            collections = collections,
            yearlyActivityCount = yearCount,
            preferences = triple.first,
            cacheSizeBytes = triple.second,
            statusMessage = triple.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState()
    )

    fun refreshCacheSize() {
        viewModelScope.launch {
            cacheSizeFlow.value = artworkCacheManager.getCacheSizeBytes()
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            artworkCacheManager.clearCache()
            cacheSizeFlow.value = artworkCacheManager.getCacheSizeBytes()
            statusMessageFlow.value = "Artwork cache cleared."
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesManager.setThemeMode(mode) }
    }

    fun setLibraryLayout(layout: LibraryLayout) {
        viewModelScope.launch { preferencesManager.setLibraryLayout(layout) }
    }

    fun setArtworkCachingEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setArtworkCachingEnabled(enabled) }
    }

    fun setWifiOnlyRefresh(wifiOnly: Boolean) {
        viewModelScope.launch { preferencesManager.setWifiOnlyMetadataRefresh(wifiOnly) }
    }

    fun saveApiConfig(tmdbKey: String, igdbProxyUrl: String) {
        viewModelScope.launch {
            preferencesManager.setTmdbApiKeyOverride(tmdbKey)
            preferencesManager.setIgdbProxyUrlOverride(igdbProxyUrl)
            statusMessageFlow.value = "API settings saved."
        }
    }

    fun createCollection(name: String, description: String?) {
        if (name.isBlank()) return
        viewModelScope.launch {
            collectionRepository.createCollection(name, description)
        }
    }

    suspend fun exportBackupJson(): String = backupManager.exportToJson()

    suspend fun exportLetterboxdCsv(): String = backupManager.exportToLetterboxdCsv()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            backupManager.importFromJson(rawJson, replaceExisting = true)
                .onSuccess { count ->
                    statusMessageFlow.value = "Imported $count media entries successfully."
                }
                .onFailure { err ->
                    statusMessageFlow.value = "Import failed: ${err.localizedMessage}"
                }
        }
    }

    fun setStatusMessage(msg: String?) {
        statusMessageFlow.value = msg
    }
}
