package com.pocketwatch.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pocketwatch.app.core.database.entity.MediaTagCrossRef
import com.pocketwatch.app.core.database.entity.TagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {

    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun observeAllTags(): Flow<List<TagEntity>>

    @Query(
        """
        SELECT t.* FROM tags t
        INNER JOIN media_tag_cross_ref mt ON t.id = mt.tagId
        WHERE mt.mediaItemId = :mediaItemId
        ORDER BY t.name ASC
        """
    )
    fun observeTagsForMedia(mediaItemId: Long): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): TagEntity?

    @Query("SELECT * FROM tags")
    suspend fun getAllTagsOnce(): List<TagEntity>

    @Query("SELECT * FROM media_tag_cross_ref")
    suspend fun getAllTagCrossRefsOnce(): List<MediaTagCrossRef>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllTags(tags: List<TagEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMediaTagRef(ref: MediaTagCrossRef)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllTagRefs(refs: List<MediaTagCrossRef>)

    @Query("DELETE FROM media_tag_cross_ref WHERE mediaItemId = :mediaItemId")
    suspend fun clearTagsForMedia(mediaItemId: Long)

    @Query("DELETE FROM tags")
    suspend fun deleteAllTags()

    @Query("DELETE FROM media_tag_cross_ref")
    suspend fun deleteAllTagRefs()
}
