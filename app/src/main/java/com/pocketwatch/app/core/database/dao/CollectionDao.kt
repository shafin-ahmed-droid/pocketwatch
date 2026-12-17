package com.pocketwatch.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.pocketwatch.app.core.database.entity.CollectionEntity
import com.pocketwatch.app.core.database.entity.CollectionMediaCrossRef
import com.pocketwatch.app.core.database.entity.CollectionWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionDao {

    @Transaction
    @Query("SELECT * FROM collections ORDER BY updatedAt DESC")
    fun observeAllCollectionsWithItems(): Flow<List<CollectionWithItems>>

    @Transaction
    @Query("SELECT * FROM collections ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecentCollections(limit: Int): Flow<List<CollectionWithItems>>

    @Transaction
    @Query("SELECT * FROM collections WHERE id = :collectionId")
    fun observeCollectionWithItems(collectionId: Long): Flow<CollectionWithItems?>

    @Query(
        """
        SELECT c.* FROM collections c
        INNER JOIN collection_media_cross_ref cm ON c.id = cm.collectionId
        WHERE cm.mediaItemId = :mediaItemId
        ORDER BY c.name ASC
        """
    )
    fun observeCollectionsForMedia(mediaItemId: Long): Flow<List<CollectionEntity>>

    @Query(
        """
        SELECT * FROM collections
        WHERE name LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%'
        ORDER BY updatedAt DESC
        """
    )
    fun searchCollections(query: String): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM collections")
    suspend fun getAllCollectionsOnce(): List<CollectionEntity>

    @Query("SELECT * FROM collection_media_cross_ref")
    suspend fun getAllCrossRefsOnce(): List<CollectionMediaCrossRef>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: CollectionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllCollections(collections: List<CollectionEntity>)

    @Update
    suspend fun updateCollection(collection: CollectionEntity)

    @Query("DELETE FROM collections WHERE id = :collectionId")
    suspend fun deleteCollectionById(collectionId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addMediaToCollection(crossRef: CollectionMediaCrossRef)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllCrossRefs(refs: List<CollectionMediaCrossRef>)

    @Query("DELETE FROM collection_media_cross_ref WHERE collectionId = :collectionId AND mediaItemId = :mediaItemId")
    suspend fun removeMediaFromCollection(collectionId: Long, mediaItemId: Long)

    @Query("DELETE FROM collections")
    suspend fun deleteAllCollections()

    @Query("DELETE FROM collection_media_cross_ref")
    suspend fun deleteAllCrossRefs()
}
