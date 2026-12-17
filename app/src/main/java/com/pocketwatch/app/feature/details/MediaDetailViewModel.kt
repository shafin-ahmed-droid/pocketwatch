package com.pocketwatch.app.feature.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pocketwatch.app.data.repository.CollectionRepository
import com.pocketwatch.app.data.repository.MediaRepository
import com.pocketwatch.app.domain.model.MediaCollection
import com.pocketwatch.app.domain.model.MediaDetailBundle
import com.pocketwatch.app.domain.model.TrackingStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MediaDetailUiState(
    val bundle: MediaDetailBundle? = null,
    val allCollections: List<MediaCollection> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class MediaDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val mediaRepository: MediaRepository,
    private val collectionRepository: CollectionRepository
) : ViewModel() {

    private val mediaId: Long = checkNotNull(savedStateHandle["mediaId"])

    val uiState: StateFlow<MediaDetailUiState> = combine(
        mediaRepository.observeMediaDetail(mediaId),
        collectionRepository.observeAllCollections()
    ) { bundle, collections ->
        MediaDetailUiState(
            bundle = bundle,
            allCollections = collections,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MediaDetailUiState()
    )

    fun toggleFavorite() {
        viewModelScope.launch {
            mediaRepository.toggleFavorite(mediaId)
        }
    }

    fun updatePersonalDetails(
        status: TrackingStatus,
        rating: Float?,
        review: String?,
        privateNotes: String?,
        readingProgressPages: Int?,
        tagsInput: String
    ) {
        val currentFav = uiState.value.bundle?.item?.isFavorite ?: false
        val tags = tagsInput.split(",").map { it.trim() }.filter { it.isNotBlank() }
        viewModelScope.launch {
            mediaRepository.updatePersonalDetails(
                mediaId = mediaId,
                status = status,
                rating = rating,
                review = review,
                privateNotes = privateNotes,
                isFavorite = currentFav,
                readingProgressPages = readingProgressPages,
                tags = tags
            )
        }
    }

    fun logNewExperience(
        consumedAt: Long,
        status: TrackingStatus,
        rating: Float?,
        notes: String?
    ) {
        viewModelScope.launch {
            mediaRepository.addConsumptionLog(
                mediaId = mediaId,
                consumedAt = consumedAt,
                status = status,
                rating = rating,
                notes = notes
            )
        }
    }

    fun deleteConsumptionLog(logId: Long) {
        viewModelScope.launch {
            mediaRepository.deleteConsumptionLog(logId)
        }
    }

    fun toggleCollectionMembership(collectionId: Long, isCurrentlyMember: Boolean) {
        viewModelScope.launch {
            if (isCurrentlyMember) {
                collectionRepository.removeMediaFromCollection(collectionId, mediaId)
            } else {
                collectionRepository.addMediaToCollection(collectionId, mediaId)
            }
        }
    }

    fun createCollectionAndAdd(name: String, description: String?) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val colId = collectionRepository.createCollection(name, description)
            collectionRepository.addMediaToCollection(colId, mediaId)
        }
    }

    fun deleteEntry(onDeleted: () -> Unit) {
        viewModelScope.launch {
            mediaRepository.deleteMediaItem(mediaId)
            onDeleted()
        }
    }
}
