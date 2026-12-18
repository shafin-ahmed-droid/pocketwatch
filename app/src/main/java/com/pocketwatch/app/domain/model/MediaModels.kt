package com.pocketwatch.app.domain.model

enum class MediaCategory(
    val displayName: String,
    val singularName: String,
    val aspectRatio: Float
) {
    MOVIE("Movies", "Movie", 2f / 3f),
    TV_SHOW("TV Shows", "TV Show", 2f / 3f);

    fun availableStatuses(): List<TrackingStatus> = listOf(
        TrackingStatus.PLANNED,
        TrackingStatus.IN_PROGRESS,
        TrackingStatus.COMPLETED
    )

    fun statusLabel(status: TrackingStatus): String = when (status) {
        TrackingStatus.PLANNED -> "Planned"
        TrackingStatus.IN_PROGRESS -> "Watching"
        TrackingStatus.COMPLETED -> "Watched"
    }

    fun actionVerbPast(): String = "Watched"
}

enum class TrackingStatus {
    PLANNED,
    IN_PROGRESS,
    COMPLETED
}

enum class ExternalSource {
    TMDB,
    MANUAL
}

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

enum class LibraryLayout {
    GRID,
    LIST
}

enum class LibrarySortOrder(val label: String) {
    RECENTLY_ADDED("Recently Added"),
    ALPHABETICAL("Alphabetical"),
    HIGHEST_RATED("Highest Rated")
}

data class MediaItem(
    val id: Long = 0,
    val category: MediaCategory,
    val externalSource: ExternalSource,
    val externalId: String,
    val title: String,
    val subtitleOrCreator: String? = null,
    val releaseYear: Int? = null,
    val releaseDate: String? = null,
    val description: String? = null,
    val genres: List<String> = emptyList(),
    val runtimeOrDurationMinutes: Int? = null,
    val pageCount: Int? = null,
    val isbn: String? = null,
    val platforms: List<String> = emptyList(),
    val trackList: List<String> = emptyList(),
    val castOrCrew: List<String> = emptyList(),
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val localArtworkPath: String? = null,
    val metadataUpdatedAt: Long = System.currentTimeMillis(),
    val trackingStatus: TrackingStatus = TrackingStatus.COMPLETED,
    val personalRating: Float? = null,
    val personalReview: String? = null,
    val privateNotes: String? = null,
    val isFavorite: Boolean = false,
    val readingProgressPages: Int? = null,
    val addedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class ConsumptionLog(
    val id: Long = 0,
    val mediaItemId: Long,
    val consumedAt: Long,
    val ratingAtTime: Float? = null,
    val notes: String? = null,
    val statusSnapshot: TrackingStatus,
    val isReexperience: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class ActivityLogEntry(
    val log: ConsumptionLog,
    val mediaItem: MediaItem
)

data class MediaCollection(
    val id: Long = 0,
    val name: String,
    val description: String? = null,
    val coverArtworkUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val itemCount: Int = 0,
    val previewArtworks: List<String> = emptyList()
)

data class Tag(
    val id: Long = 0,
    val name: String
)

data class ExternalSearchResult(
    val externalSource: ExternalSource,
    val externalId: String,
    val category: MediaCategory,
    val title: String,
    val subtitleOrCreator: String? = null,
    val releaseYear: Int? = null,
    val releaseDate: String? = null,
    val description: String? = null,
    val genres: List<String> = emptyList(),
    val runtimeOrDurationMinutes: Int? = null,
    val pageCount: Int? = null,
    val isbn: String? = null,
    val platforms: List<String> = emptyList(),
    val trackList: List<String> = emptyList(),
    val castOrCrew: List<String> = emptyList(),
    val posterUrl: String? = null,
    val backdropUrl: String? = null
)

data class MediaDetailBundle(
    val item: MediaItem,
    val logs: List<ConsumptionLog>,
    val collections: List<MediaCollection>,
    val tags: List<Tag>
)
