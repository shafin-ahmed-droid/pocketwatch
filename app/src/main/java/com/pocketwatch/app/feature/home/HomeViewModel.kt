package com.pocketwatch.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pocketwatch.app.data.repository.CollectionRepository
import com.pocketwatch.app.data.repository.MediaRepository
import com.pocketwatch.app.domain.model.ActivityLogEntry
import com.pocketwatch.app.domain.model.MediaCollection
import com.pocketwatch.app.domain.model.MediaItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class HomeUiState(
    val currentlyConsuming: List<MediaItem> = emptyList(),
    val recentlyLogged: List<MediaItem> = emptyList(),
    val recentActivity: List<ActivityLogEntry> = emptyList(),
    val collections: List<MediaCollection> = emptyList(),
    val totalCount: Int = 0
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    mediaRepository: MediaRepository,
    collectionRepository: CollectionRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        mediaRepository.observeCurrentlyConsuming(),
        mediaRepository.observeRecentlyAdded(10),
        mediaRepository.observeRecentActivity(12),
        collectionRepository.observeRecentCollections(6),
        mediaRepository.observeAllMedia()
    ) { consuming, recent, activity, collections, all ->
        HomeUiState(
            currentlyConsuming = consuming,
            recentlyLogged = recent,
            recentActivity = activity,
            collections = collections,
            totalCount = all.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )
}
