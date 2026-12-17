package com.pocketwatch.app.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pocketwatch.app.core.datastore.UserPreferencesManager
import com.pocketwatch.app.data.repository.CollectionRepository
import com.pocketwatch.app.data.repository.MediaRepository
import com.pocketwatch.app.domain.model.LibraryLayout
import com.pocketwatch.app.domain.model.LibrarySortOrder
import com.pocketwatch.app.domain.model.MediaCategory
import com.pocketwatch.app.domain.model.MediaCollection
import com.pocketwatch.app.domain.model.MediaItem
import com.pocketwatch.app.domain.model.TrackingStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LibraryUiState(
    val selectedCategory: MediaCategory = MediaCategory.MOVIE,
    val layout: LibraryLayout = LibraryLayout.GRID,
    val sortOrder: LibrarySortOrder = LibrarySortOrder.RECENTLY_ADDED,
    val statusFilter: TrackingStatus? = null,
    val favoritesOnly: Boolean = false,
    val searchQuery: String = "",
    val items: List<MediaItem> = emptyList(),
    val collections: List<MediaCollection> = emptyList()
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    collectionRepository: CollectionRepository,
    private val preferencesManager: UserPreferencesManager
) : ViewModel() {

    private val selectedCategory = MutableStateFlow(MediaCategory.MOVIE)
    private val sortOrder = MutableStateFlow(LibrarySortOrder.RECENTLY_ADDED)
    private val statusFilter = MutableStateFlow<TrackingStatus?>(null)
    private val favoritesOnly = MutableStateFlow(false)
    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<LibraryUiState> = combine(
        mediaRepository.observeAllMedia(),
        collectionRepository.observeAllCollections(),
        preferencesManager.preferences,
        combine(
            selectedCategory,
            sortOrder,
            statusFilter,
            favoritesOnly,
            searchQuery
        ) { cat, sort, status, fav, query ->
            FilterParams(cat, sort, status, fav, query)
        }
    ) { allItems, collections, prefs, params ->
        val filtered = allItems
            .asSequence()
            .filter { it.category == params.category }
            .filter { params.statusFilter == null || it.trackingStatus == params.statusFilter }
            .filter { !params.favoritesOnly || it.isFavorite }
            .filter { item ->
                val q = params.query.trim()
                q.isBlank() ||
                    item.title.contains(q, ignoreCase = true) ||
                    (item.subtitleOrCreator?.contains(q, ignoreCase = true) == true) ||
                    item.genres.any { it.contains(q, ignoreCase = true) }
            }
            .let { seq ->
                when (params.sortOrder) {
                    LibrarySortOrder.RECENTLY_ADDED -> seq.sortedByDescending { it.addedAt }
                    LibrarySortOrder.ALPHABETICAL -> seq.sortedBy { it.title.lowercase() }
                    LibrarySortOrder.HIGHEST_RATED -> seq.sortedByDescending { it.personalRating ?: -1f }
                }
            }
            .toList()

        LibraryUiState(
            selectedCategory = params.category,
            layout = prefs.libraryLayout,
            sortOrder = params.sortOrder,
            statusFilter = params.statusFilter,
            favoritesOnly = params.favoritesOnly,
            searchQuery = params.query,
            items = filtered,
            collections = collections
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState()
    )

    fun selectCategory(category: MediaCategory) {
        selectedCategory.value = category
    }

    fun toggleLayout() {
        viewModelScope.launch {
            val next = if (uiState.value.layout == LibraryLayout.GRID) {
                LibraryLayout.LIST
            } else {
                LibraryLayout.GRID
            }
            preferencesManager.setLibraryLayout(next)
        }
    }

    fun setSortOrder(order: LibrarySortOrder) {
        sortOrder.value = order
    }

    fun setStatusFilter(status: TrackingStatus?) {
        statusFilter.value = status
    }

    fun toggleFavoritesOnly() {
        favoritesOnly.value = !favoritesOnly.value
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun createCollection(name: String, description: String?) {
        // Delegated to CollectionRepository via CollectionsViewModel or directly
    }

    private data class FilterParams(
        val category: MediaCategory,
        val sortOrder: LibrarySortOrder,
        val statusFilter: TrackingStatus?,
        val favoritesOnly: Boolean,
        val query: String
    )
}
