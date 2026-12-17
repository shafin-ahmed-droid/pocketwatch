package com.pocketwatch.app.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.pocketwatch.app.core.database.entity.MediaItemEntity
import com.pocketwatch.app.domain.model.ExternalSource
import com.pocketwatch.app.domain.model.MediaCategory
import com.pocketwatch.app.domain.model.TrackingStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDao {

    @Query("SELECT * FROM media_items ORDER BY addedAt DESC")
    fun observeAllMedia(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items")
    suspend fun getAllMediaOnce(): List<MediaItemEntity>

    @Query("SELECT * FROM media_items WHERE category = :category ORDER BY addedAt DESC")
    fun observeByCategory(category: MediaCategory): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE trackingStatus = :status ORDER BY updatedAt DESC")
    fun observeByStatus(status: TrackingStatus): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isFavorite = 1 ORDER BY updatedAt DESC")
    fun observeFavorites(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items ORDER BY addedAt DESC LIMIT :limit")
    fun observeRecentlyAdded(limit: Int): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE id = :id")
    fun observeById(id: Long): Flow<MediaItemEntity?>

    @Query("SELECT * FROM media_items WHERE id = :id")
    suspend fun getById(id: Long): MediaItemEntity?

    @Query(
        "SELECT * FROM media_items WHERE category = :category AND externalSource = :source AND externalId = :externalId LIMIT 1"
    )
    suspend fun findByExternalKey(
        category: MediaCategory,
        source: ExternalSource,
        externalId: String
    ): MediaItemEntity?

    @Query(
        """
        SELECT * FROM media_items
        WHERE title LIKE '%' || :query || '%'
           OR subtitleOrCreator LIKE '%' || :query || '%'
           OR personalReview LIKE '%' || :query || '%'
           OR privateNotes LIKE '%' || :query || '%'
           OR genres LIKE '%' || :query || '%'
        ORDER BY updatedAt DESC
        """
    )
    fun searchLocalMedia(query: String): Flow<List<MediaItemEntity>>

    @Query("SELECT COUNT(*) FROM media_items")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM media_items WHERE category = :category AND trackingStatus = :status")
    fun observeCountByCategoryAndStatus(
        category: MediaCategory,
        status: TrackingStatus
    ): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: MediaItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplaceAll(items: List<MediaItemEntity>)

    @Update
    suspend fun update(item: MediaItemEntity)

    @Delete
    suspend fun delete(item: MediaItemEntity)

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM media_items")
    suspend fun deleteAll()
}
