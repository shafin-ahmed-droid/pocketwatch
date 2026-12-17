package com.pocketwatch.app.data.repository

import com.pocketwatch.app.core.database.dao.CollectionDao
import com.pocketwatch.app.core.database.dao.ConsumptionLogDao
import com.pocketwatch.app.core.database.dao.MediaDao
import com.pocketwatch.app.core.database.dao.TagDao
import com.pocketwatch.app.core.database.entity.ConsumptionLogEntity
import com.pocketwatch.app.core.database.entity.MediaItemEntity
import com.pocketwatch.app.core.database.entity.MediaTagCrossRef
import com.pocketwatch.app.core.database.entity.TagEntity
import com.pocketwatch.app.data.mapper.toDomain
import com.pocketwatch.app.data.mapper.toEntity
import com.pocketwatch.app.data.mapper.toMediaItemEntity
import com.pocketwatch.app.domain.model.ActivityLogEntry
import com.pocketwatch.app.domain.model.ExternalSearchResult
import com.pocketwatch.app.domain.model.MediaCategory
import com.pocketwatch.app.domain.model.MediaDetailBundle
import com.pocketwatch.app.domain.model.MediaItem
import com.pocketwatch.app.domain.model.Tag
import com.pocketwatch.app.domain.model.TrackingStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaRepository @Inject constructor(
    private val mediaDao: MediaDao,
    private val consumptionLogDao: ConsumptionLogDao,
    private val collectionDao: CollectionDao,
    private val tagDao: TagDao,
    private val artworkCacheManager: ArtworkCacheManager
) {
    fun observeAllMedia(): Flow<List<MediaItem>> =
        mediaDao.observeAllMedia().map { list -> list.map { it.toDomain() } }

    fun observeByCategory(category: MediaCategory): Flow<List<MediaItem>> =
        mediaDao.observeByCategory(category).map { list -> list.map { it.toDomain() } }

    fun observeCurrentlyConsuming(): Flow<List<MediaItem>> =
        mediaDao.observeByStatus(TrackingStatus.IN_PROGRESS).map { list -> list.map { it.toDomain() } }

    fun observeRecentlyAdded(limit: Int = 12): Flow<List<MediaItem>> =
        mediaDao.observeRecentlyAdded(limit).map { list -> list.map { it.toDomain() } }

    fun observeFavorites(): Flow<List<MediaItem>> =
        mediaDao.observeFavorites().map { list -> list.map { it.toDomain() } }

    fun observeRecentActivity(limit: Int = 20): Flow<List<ActivityLogEntry>> =
        consumptionLogDao.observeRecentActivity(limit).map { rows -> rows.map { it.toDomain() } }

    fun observeAllActivity(): Flow<List<ActivityLogEntry>> =
        consumptionLogDao.observeAllActivity().map { rows -> rows.map { it.toDomain() } }

    fun observeAllTags(): Flow<List<Tag>> =
        tagDao.observeAllTags().map { list -> list.map { it.toDomain() } }

    fun searchLocalMedia(query: String): Flow<List<MediaItem>> =
        mediaDao.searchLocalMedia(query).map { list -> list.map { it.toDomain() } }

    fun observeMediaDetail(mediaId: Long): Flow<MediaDetailBundle?> = combine(
        mediaDao.observeById(mediaId),
        consumptionLogDao.observeLogsForMedia(mediaId),
        collectionDao.observeCollectionsForMedia(mediaId),
        tagDao.observeTagsForMedia(mediaId)
    ) { itemEntity, logs, collections, tags ->
        itemEntity?.let { entity ->
            MediaDetailBundle(
                item = entity.toDomain(),
                logs = logs.map { it.toDomain() },
                collections = collections.map { it.toDomain() },
                tags = tags.map { it.toDomain() }
            )
        }
    }

    suspend fun getMediaById(id: Long): MediaItem? = mediaDao.getById(id)?.toDomain()

    /**
     * Saves or updates a media item from an external search result (or manual entry),
     * deduplicating by (category, externalSource, externalId), and appends a ConsumptionLog.
     */
    suspend fun logMediaEntry(
        searchResult: ExternalSearchResult,
        status: TrackingStatus,
        rating: Float?,
        review: String?,
        privateNotes: String?,
        consumedAt: Long,
        isFavorite: Boolean,
        tags: List<String>,
        readingProgressPages: Int? = null
    ): Long {
        val now = System.currentTimeMillis()
        val existing = mediaDao.findByExternalKey(
            category = searchResult.category,
            source = searchResult.externalSource,
            externalId = searchResult.externalId
        )

        val mediaId: Long
        val isReexperience: Boolean

        if (existing != null) {
            mediaId = existing.id
            isReexperience = true
            val cachedPath = existing.localArtworkPath ?: artworkCacheManager.cacheArtwork(
                url = searchResult.posterUrl ?: existing.posterUrl,
                cacheKey = "${searchResult.category.name}_${searchResult.externalSource.name}_${searchResult.externalId}"
            )
            mediaDao.update(
                existing.copy(
                    trackingStatus = status,
                    personalRating = rating ?: existing.personalRating,
                    personalReview = review?.takeIf { it.isNotBlank() } ?: existing.personalReview,
                    privateNotes = privateNotes?.takeIf { it.isNotBlank() } ?: existing.privateNotes,
                    isFavorite = isFavorite || existing.isFavorite,
                    readingProgressPages = readingProgressPages ?: existing.readingProgressPages,
                    localArtworkPath = cachedPath,
                    updatedAt = now
                )
            )
        } else {
            isReexperience = false
            val cachedPath = artworkCacheManager.cacheArtwork(
                url = searchResult.posterUrl,
                cacheKey = "${searchResult.category.name}_${searchResult.externalSource.name}_${searchResult.externalId}"
            )
            val entity = searchResult.toMediaItemEntity(now).copy(
                trackingStatus = status,
                personalRating = rating,
                personalReview = review?.takeIf { it.isNotBlank() },
                privateNotes = privateNotes?.takeIf { it.isNotBlank() },
                isFavorite = isFavorite,
                readingProgressPages = readingProgressPages,
                localArtworkPath = cachedPath
            )
            mediaId = mediaDao.insert(entity)
        }

        consumptionLogDao.insert(
            ConsumptionLogEntity(
                mediaItemId = mediaId,
                consumedAt = consumedAt,
                ratingAtTime = rating,
                notes = review?.takeIf { it.isNotBlank() },
                statusSnapshot = status,
                isReexperience = isReexperience,
                createdAt = now
            )
        )

        replaceTagsForMedia(mediaId, tags)
        return mediaId
    }

    suspend fun updatePersonalDetails(
        mediaId: Long,
        status: TrackingStatus,
        rating: Float?,
        review: String?,
        privateNotes: String?,
        isFavorite: Boolean,
        readingProgressPages: Int?,
        tags: List<String>
    ) {
        val existing = mediaDao.getById(mediaId) ?: return
        mediaDao.update(
            existing.copy(
                trackingStatus = status,
                personalRating = rating,
                personalReview = review?.takeIf { it.isNotBlank() },
                privateNotes = privateNotes?.takeIf { it.isNotBlank() },
                isFavorite = isFavorite,
                readingProgressPages = readingProgressPages,
                updatedAt = System.currentTimeMillis()
            )
        )
        replaceTagsForMedia(mediaId, tags)
    }

    suspend fun addConsumptionLog(
        mediaId: Long,
        consumedAt: Long,
        status: TrackingStatus,
        rating: Float?,
        notes: String?
    ) {
        val existing = mediaDao.getById(mediaId) ?: return
        val now = System.currentTimeMillis()
        consumptionLogDao.insert(
            ConsumptionLogEntity(
                mediaItemId = mediaId,
                consumedAt = consumedAt,
                ratingAtTime = rating,
                notes = notes?.takeIf { it.isNotBlank() },
                statusSnapshot = status,
                isReexperience = true,
                createdAt = now
            )
        )
        mediaDao.update(
            existing.copy(
                trackingStatus = status,
                personalRating = rating ?: existing.personalRating,
                updatedAt = now
            )
        )
    }

    suspend fun toggleFavorite(mediaId: Long) {
        val existing = mediaDao.getById(mediaId) ?: return
        mediaDao.update(
            existing.copy(
                isFavorite = !existing.isFavorite,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteConsumptionLog(logId: Long) {
        consumptionLogDao.deleteById(logId)
    }

    suspend fun deleteMediaItem(mediaId: Long) {
        mediaDao.deleteById(mediaId)
    }

    suspend fun updateMetadataFromRefresh(item: MediaItemEntity) {
        mediaDao.update(item)
    }

    private suspend fun replaceTagsForMedia(mediaId: Long, rawTags: List<String>) {
        tagDao.clearTagsForMedia(mediaId)
        val normalized = rawTags.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct()
        for (name in normalized) {
            val existingTag = tagDao.findByName(name)
            val tagId = existingTag?.id ?: tagDao.insertTag(TagEntity(name = name)).let { inserted ->
                if (inserted == -1L) tagDao.findByName(name)?.id ?: 0L else inserted
            }
            if (tagId > 0L) {
                tagDao.insertMediaTagRef(MediaTagCrossRef(mediaItemId = mediaId, tagId = tagId))
            }
        }
    }
}
