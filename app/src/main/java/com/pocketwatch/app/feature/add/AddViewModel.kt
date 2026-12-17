package com.pocketwatch.app.feature.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pocketwatch.app.data.repository.ExternalSearchRepository
import com.pocketwatch.app.data.repository.MediaRepository
import com.pocketwatch.app.domain.model.ExternalSearchResult
import com.pocketwatch.app.domain.model.ExternalSource
import com.pocketwatch.app.domain.model.MediaCategory
import com.pocketwatch.app.domain.model.TrackingStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class ExternalSearchUiState(
    val query: String = "",
    val isLoading: Boolean = false,
    val results: List<ExternalSearchResult> = emptyList(),
    val errorMessage: String? = null,
    val hasSearched: Boolean = false
)

data class LogMediaUiState(
    val isLoadingDetails: Boolean = false,
    val isSaving: Boolean = false,
    val selectedResult: ExternalSearchResult? = null,
    val manualTitle: String = "",
    val manualCreator: String = "",
    val manualYear: String = "",
    val status: TrackingStatus = TrackingStatus.COMPLETED,
    val rating: Float? = null,
    val review: String = "",
    val privateNotes: String = "",
    val consumedAt: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val tagsInput: String = "",
    val readingProgressPages: String = "",
    val errorMessage: String? = null
)

@HiltViewModel
class AddViewModel @Inject constructor(
    private val externalSearchRepository: ExternalSearchRepository,
    private val mediaRepository: MediaRepository
) : ViewModel() {

    private val _searchState = MutableStateFlow(ExternalSearchUiState())
    val searchState: StateFlow<ExternalSearchUiState> = _searchState.asStateFlow()

    private val _logState = MutableStateFlow(LogMediaUiState())
    val logState: StateFlow<LogMediaUiState> = _logState.asStateFlow()

    private var searchJob: Job? = null

    fun onSearchQueryChanged(category: MediaCategory, query: String) {
        _searchState.update { it.copy(query = query, errorMessage = null) }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _searchState.update { it.copy(results = emptyList(), isLoading = false, hasSearched = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(450)
            executeSearch(category, query)
        }
    }

    fun submitSearch(category: MediaCategory) {
        val q = _searchState.value.query
        if (q.isBlank()) return
        searchJob?.cancel()
        viewModelScope.launch {
            executeSearch(category, q)
        }
    }

    private suspend fun executeSearch(category: MediaCategory, query: String) {
        _searchState.update { it.copy(isLoading = true, errorMessage = null) }
        externalSearchRepository.search(category, query)
            .onSuccess { results ->
                _searchState.update {
                    it.copy(
                        isLoading = false,
                        results = results,
                        hasSearched = true,
                        errorMessage = null
                    )
                }
            }
            .onFailure { error ->
                _searchState.update {
                    it.copy(
                        isLoading = false,
                        results = emptyList(),
                        hasSearched = true,
                        errorMessage = error.localizedMessage ?: "Unable to reach external service."
                    )
                }
            }
    }

    fun loadForLogging(category: MediaCategory, externalId: String?, isManual: Boolean) {
        if (isManual || externalId.isNullOrBlank()) {
            _logState.value = LogMediaUiState(
                selectedResult = null,
                status = TrackingStatus.COMPLETED
            )
            return
        }

        val cached = externalSearchRepository.getCachedResult(category, externalId)
        _logState.value = LogMediaUiState(
            isLoadingDetails = true,
            selectedResult = cached,
            status = TrackingStatus.COMPLETED
        )

        viewModelScope.launch {
            externalSearchRepository.fetchFullDetails(category, externalId)
                .onSuccess { detailed ->
                    _logState.update {
                        it.copy(isLoadingDetails = false, selectedResult = detailed)
                    }
                }
                .onFailure {
                    _logState.update { it.copy(isLoadingDetails = false) }
                }
        }
    }

    fun updateManualTitle(value: String) = _logState.update { it.copy(manualTitle = value) }
    fun updateManualCreator(value: String) = _logState.update { it.copy(manualCreator = value) }
    fun updateManualYear(value: String) = _logState.update { it.copy(manualYear = value) }
    fun updateStatus(status: TrackingStatus) = _logState.update { it.copy(status = status) }
    fun updateRating(rating: Float?) = _logState.update { it.copy(rating = rating) }
    fun updateReview(review: String) = _logState.update { it.copy(review = review) }
    fun updatePrivateNotes(notes: String) = _logState.update { it.copy(privateNotes = notes) }
    fun updateConsumedAt(epochMillis: Long) = _logState.update { it.copy(consumedAt = epochMillis) }
    fun toggleFavorite() = _logState.update { it.copy(isFavorite = !it.isFavorite) }
    fun updateTagsInput(tags: String) = _logState.update { it.copy(tagsInput = tags) }
    fun updateReadingProgress(pages: String) = _logState.update { it.copy(readingProgressPages = pages) }

    fun saveEntry(
        category: MediaCategory,
        onSaved: (Long) -> Unit
    ) {
        val current = _logState.value
        val resultToSave = current.selectedResult ?: run {
            val title = current.manualTitle.trim()
            if (title.isBlank()) {
                _logState.update { it.copy(errorMessage = "Please enter a title.") }
                return
            }
            ExternalSearchResult(
                externalSource = ExternalSource.MANUAL,
                externalId = "manual_${UUID.randomUUID()}",
                category = category,
                title = title,
                subtitleOrCreator = current.manualCreator.trim().ifBlank { null },
                releaseYear = current.manualYear.trim().toIntOrNull()
            )
        }

        _logState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching {
                val tags = current.tagsInput.split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }

                mediaRepository.logMediaEntry(
                    searchResult = resultToSave,
                    status = current.status,
                    rating = current.rating,
                    review = current.review,
                    privateNotes = current.privateNotes,
                    consumedAt = current.consumedAt,
                    isFavorite = current.isFavorite,
                    tags = tags,
                    readingProgressPages = current.readingProgressPages.toIntOrNull()
                )
            }.onSuccess { mediaId ->
                _logState.update { it.copy(isSaving = false) }
                onSaved(mediaId)
            }.onFailure { err ->
                _logState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = err.localizedMessage ?: "Failed to save entry."
                    )
                }
            }
        }
    }
}
