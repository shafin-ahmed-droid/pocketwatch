package com.pocketwatch.app.data.mapper

import com.pocketwatch.app.core.database.entity.ActivityLogRow
import com.pocketwatch.app.core.database.entity.CollectionEntity
import com.pocketwatch.app.core.database.entity.CollectionWithItems
import com.pocketwatch.app.core.database.entity.ConsumptionLogEntity
import com.pocketwatch.app.core.database.entity.MediaItemEntity
import com.pocketwatch.app.core.database.entity.TagEntity
import com.pocketwatch.app.domain.model.ActivityLogEntry
import com.pocketwatch.app.domain.model.ConsumptionLog
import com.pocketwatch.app.domain.model.ExternalSearchResult
import com.pocketwatch.app.domain.model.MediaCollection
import com.pocketwatch.app.domain.model.MediaItem
import com.pocketwatch.app.domain.model.Tag

fun MediaItemEntity.toDomain(): MediaItem = MediaItem(
    id = id,
    category = category,
    externalSource = externalSource,
    externalId = externalId,
    title = title,
    subtitleOrCreator = subtitleOrCreator,
    releaseYear = releaseYear,
    releaseDate = releaseDate,
    description = description,
    genres = genres,
    runtimeOrDurationMinutes = runtimeOrDurationMinutes,
    pageCount = pageCount,
    isbn = isbn,
    platforms = platforms,
    trackList = trackList,
    castOrCrew = castOrCrew,
    posterUrl = posterUrl,
    backdropUrl = backdropUrl,
    localArtworkPath = localArtworkPath,
    metadataUpdatedAt = metadataUpdatedAt,
    trackingStatus = trackingStatus,
    personalRating = personalRating,
    personalReview = personalReview,
    privateNotes = privateNotes,
    isFavorite = isFavorite,
    readingProgressPages = readingProgressPages,
    addedAt = addedAt,
    updatedAt = updatedAt
)

fun MediaItem.toEntity(): MediaItemEntity = MediaItemEntity(
    id = id,
    category = category,
    externalSource = externalSource,
    externalId = externalId,
    title = title,
    subtitleOrCreator = subtitleOrCreator,
    releaseYear = releaseYear,
    releaseDate = releaseDate,
    description = description,
    genres = genres,
    runtimeOrDurationMinutes = runtimeOrDurationMinutes,
    pageCount = pageCount,
    isbn = isbn,
    platforms = platforms,
    trackList = trackList,
    castOrCrew = castOrCrew,
    posterUrl = posterUrl,
    backdropUrl = backdropUrl,
    localArtworkPath = localArtworkPath,
    metadataUpdatedAt = metadataUpdatedAt,
    trackingStatus = trackingStatus,
    personalRating = personalRating,
    personalReview = personalReview,
    privateNotes = privateNotes,
    isFavorite = isFavorite,
    readingProgressPages = readingProgressPages,
    addedAt = addedAt,
    updatedAt = updatedAt
)

fun ExternalSearchResult.toMediaItemEntity(now: Long = System.currentTimeMillis()): MediaItemEntity =
    MediaItemEntity(
        category = category,
        externalSource = externalSource,
        externalId = externalId,
        title = title,
        subtitleOrCreator = subtitleOrCreator,
        releaseYear = releaseYear,
        releaseDate = releaseDate,
        description = description,
        genres = genres,
        runtimeOrDurationMinutes = runtimeOrDurationMinutes,
        pageCount = pageCount,
        isbn = isbn,
        platforms = platforms,
        trackList = trackList,
        castOrCrew = castOrCrew,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        metadataUpdatedAt = now,
        addedAt = now,
        updatedAt = now
    )

fun ConsumptionLogEntity.toDomain(): ConsumptionLog = ConsumptionLog(
    id = id,
    mediaItemId = mediaItemId,
    consumedAt = consumedAt,
    ratingAtTime = ratingAtTime,
    notes = notes,
    statusSnapshot = statusSnapshot,
    isReexperience = isReexperience,
    createdAt = createdAt
)

fun ActivityLogRow.toDomain(): ActivityLogEntry = ActivityLogEntry(
    log = log.toDomain(),
    mediaItem = mediaItem.toDomain()
)

fun CollectionEntity.toDomain(
    itemCount: Int = 0,
    previewArtworks: List<String> = emptyList()
): MediaCollection = MediaCollection(
    id = id,
    name = name,
    description = description,
    coverArtworkUrl = coverArtworkUrl,
    createdAt = createdAt,
    updatedAt = updatedAt,
    itemCount = itemCount,
    previewArtworks = previewArtworks
)

fun CollectionWithItems.toDomain(): MediaCollection = MediaCollection(
    id = collection.id,
    name = collection.name,
    description = collection.description,
    coverArtworkUrl = collection.coverArtworkUrl ?: items.firstOrNull()?.posterUrl,
    createdAt = collection.createdAt,
    updatedAt = collection.updatedAt,
    itemCount = items.size,
    previewArtworks = items.mapNotNull { it.localArtworkPath ?: it.posterUrl }.take(4)
)

fun TagEntity.toDomain(): Tag = Tag(id = id, name = name)
