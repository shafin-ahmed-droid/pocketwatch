package com.pocketwatch.app.data.repository

import com.pocketwatch.app.core.database.dao.CollectionDao
import com.pocketwatch.app.core.database.entity.CollectionEntity
import com.pocketwatch.app.core.database.entity.CollectionMediaCrossRef
import com.pocketwatch.app.data.mapper.toDomain
import com.pocketwatch.app.domain.model.MediaCollection
import com.pocketwatch.app.domain.model.MediaItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CollectionRepository @Inject constructor(
    private val collectionDao: CollectionDao
) {
    fun observeAllCollections(): Flow<List<MediaCollection>> =
        collectionDao.observeAllCollectionsWithItems().map { list ->
            list.map { it.toDomain() }
        }

    fun observeRecentCollections(limit: Int = 6): Flow<List<MediaCollection>> =
        collectionDao.observeRecentCollections(limit).map { list ->
            list.map { it.toDomain() }
        }

    fun observeCollectionDetail(collectionId: Long): Flow<Pair<MediaCollection, List<MediaItem>>?> =
        collectionDao.observeCollectionWithItems(collectionId).map { withItems ->
            withItems?.let { row ->
                row.toDomain() to row.items.map { it.toDomain() }
            }
        }

    fun searchCollections(query: String): Flow<List<MediaCollection>> =
        collectionDao.searchCollections(query).map { list -> list.map { it.toDomain() } }

    suspend fun createCollection(name: String, description: String?): Long {
        val now = System.currentTimeMillis()
        return collectionDao.insertCollection(
            CollectionEntity(
                name = name.trim(),
                description = description?.trim()?.takeIf { it.isNotBlank() },
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateCollection(id: Long, name: String, description: String?) {
        val now = System.currentTimeMillis()
        collectionDao.insertCollection(
            CollectionEntity(
                id = id,
                name = name.trim(),
                description = description?.trim()?.takeIf { it.isNotBlank() },
                updatedAt = now
            )
        )
    }

    suspend fun deleteCollection(collectionId: Long) {
        collectionDao.deleteCollectionById(collectionId)
    }

    suspend fun addMediaToCollection(collectionId: Long, mediaItemId: Long) {
        collectionDao.addMediaToCollection(
            CollectionMediaCrossRef(
                collectionId = collectionId,
                mediaItemId = mediaItemId,
                sortOrder = 0,
                addedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeMediaFromCollection(collectionId: Long, mediaItemId: Long) {
        collectionDao.removeMediaFromCollection(collectionId, mediaItemId)
    }
}
