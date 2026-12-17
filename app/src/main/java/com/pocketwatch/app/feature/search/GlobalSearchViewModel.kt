package com.pocketwatch.app.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pocketwatch.app.data.repository.CollectionRepository
import com.pocketwatch.app.data.repository.ExternalSearchRepository
import com.pocketwatch.app.data.repository.MediaRepository
import com.pocketwatch.app.domain.model.ExternalSearchResult
import com.pocketwatch.app.domain.model.MediaCategory
import com.pocketwatch.app.domain.model.MediaCollection
import com.pocketwatch.app.domain.model.MediaItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GlobalSearchUiState(
    val query: String = "",
    val externalCategory: MediaCategory = MediaCategory.MOVIE,
    val localMedia: List<MediaItem> = emptyList(),
    val localCollections: List<MediaCollection> = emptyList(),
    val externalResults: List<ExternalSearchResult> = emptyList(),
    val isSearchingExternal: Boolean = false,
    val externalError: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class GlobalSearchViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val collectionRepository: CollectionRepository,
    private val externalSearchRepository: ExternalSearchRepository
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val externalCategoryFlow = MutableStateFlow(MediaCategory.MOVIE)
    private val externalResultsFlow = MutableStateFlow<List<ExternalSearchResult>>(emptyList())
    private val isSearchingExternalFlow = MutableStateFlow(false)
    private val externalErrorFlow = MutableStateFlow<String?>(null)

    private val localMediaFlow = queryFlow.flatMapLatest { q ->
        if (q.trim().isEmpty()) flowOf(emptyList()) else mediaRepository.searchLocalMedia(q.trim())
    }

    private val localCollectionsFlow = queryFlow.flatMapLatest { q ->
        if (q.trim().isEmpty()) flowOf(emptyList()) else collectionRepository.searchCollections(q.trim())
    }

    val uiState: StateFlow<GlobalSearchUiState> = combine(
        queryFlow,
        externalCategoryFlow,
        localMediaFlow,
        localCollectionsFlow,
        combine(externalResultsFlow, isSearchingExternalFlow, externalErrorFlow) { res, loading, err ->
            Triple(res, loading, err)
        }
    ) { query, extCat, localMedia, localCols, extTriple ->
        GlobalSearchUiState(
            query = query,
            externalCategory = extCat,
            localMedia = localMedia,
            localCollections = localCols,
            externalResults = extTriple.first,
            isSearchingExternal = extTriple.second,
            externalError = extTriple.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GlobalSearchUiState()
    )

    fun onQueryChanged(q: String) {
        queryFlow.value = q
        if (q.isBlank()) {
            externalResultsFlow.value = emptyList()
            externalErrorFlow.value = null
        }
    }

    fun selectExternalCategory(category: MediaCategory) {
        externalCategoryFlow.value = category
        if (queryFlow.value.isNotBlank()) {
            searchExternal()
        }
    }

    fun searchExternal() {
        val q = queryFlow.value.trim()
        if (q.isBlank()) return
        val cat = externalCategoryFlow.value
        viewModelScope.launch {
            isSearchingExternalFlow.value = true
            externalErrorFlow.value = null
            externalSearchRepository.search(cat, q)
                .onSuccess { results ->
                    externalResultsFlow.value = results
                    isSearchingExternalFlow.value = false
                }
                .onFailure { err ->
                    externalResultsFlow.value = emptyList()
                    externalErrorFlow.value = err.localizedMessage ?: "External search failed."
                    isSearchingExternalFlow.value = false
                }
        }
    }
}
